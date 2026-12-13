package com.eventpro.service;

import com.eventpro.dto.category_billet.CategorieBilletRequestDTO;
import com.eventpro.dto.category_billet.CategorieBilletResponseDTO;
import com.eventpro.entity.CategorieBillet;
import com.eventpro.entity.Evenement;
import com.eventpro.enums.StatutEvenement;
// EXCEPTION: our custom business exceptions (handled by GlobalExceptionHandler)
import com.eventpro.exception.InsufficientStockException;
import com.eventpro.exception.ResourceNotFoundException;
import com.eventpro.exception.ValidationException;
import com.eventpro.mapper.CategorieBilletMapper;
import com.eventpro.repository.CategorieBilletRepository;
import com.eventpro.repository.EvenementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CategorieBilletService {

    private final CategorieBilletRepository categorieBilletRepository;
    private final EvenementRepository evenementRepository;
    private final CategorieBilletMapper categorieMapper;

    public CategorieBilletService(CategorieBilletRepository categorieBilletRepository, EvenementRepository evenementRepository, CategorieBilletMapper categorieMapper) {
        this.categorieBilletRepository = categorieBilletRepository;
        this.evenementRepository = evenementRepository;
        this.categorieMapper = categorieMapper;
    }

    @Transactional
    public CategorieBilletResponseDTO create(Long evenementId, CategorieBilletRequestDTO dto, Long userId, boolean admin) {

        Evenement evenement = findEvenement(evenementId);
        verifierProprietaire(evenement, userId, admin);
        verifierModifiable(evenement);   // if status termine or ANNULE can't modifiable

        // if categorie already exist don't create it again
        if (categorieBilletRepository.existsByNomIgnoreCaseAndEvenementId(dto.nom().trim(), evenementId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette categorie existe deja pour cet evenement");
        }

        long total = categorieBilletRepository.totalQuantite(evenementId) + dto.quantiteTotal();
        verifierCapacite(evenement, total);  // verifie if total billet <=  cpacite event

        CategorieBillet categorie = categorieMapper.toEntity(dto);
        categorie.setEvenement(evenement);

        return categorieMapper.toResponse(categorieBilletRepository.save(categorie));
    }

    @Transactional(readOnly = true)
    public List<CategorieBilletResponseDTO> findByEvenement(Long evenementId) {
        findEvenement(evenementId);
        return categorieMapper.toResponseList(categorieBilletRepository.findByEvenementId(evenementId));
    }

    @Transactional(readOnly = true)
    public CategorieBilletResponseDTO findOne(Long evenementId, Long categorieId) {
        return categorieMapper.toResponse(findCategorie(evenementId, categorieId));
    }

    @Transactional
    public CategorieBilletResponseDTO update(Long evenementId, Long categorieId, CategorieBilletRequestDTO dto, Long userId, boolean admin) {

        CategorieBillet categorie = findCategorie(evenementId, categorieId);
        Evenement evenement = categorie.getEvenement();
        verifierProprietaire(evenement, userId, admin);
        verifierModifiable(evenement);

        if (categorieBilletRepository.existsByNomIgnoreCaseAndEvenementIdAndIdNot(dto.nom().trim(), evenementId, categorieId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette categorie existe deja pour cet evenement");
        }

        int utilisees = categorie.getPlacesReservees() + categorie.getPlacesVendues();
        if (dto.quantiteTotal() < utilisees) {
            throw new ValidationException("La quantite totale ne peut pas etre inferieure aux places deja reservees ou vendues (" + utilisees + ")");
        }

        long autres = categorieBilletRepository.totalQuantite(evenementId) - categorie.getQuantiteTotal();
        verifierCapacite(evenement, autres + dto.quantiteTotal());

        categorieMapper.updateEntity(dto, categorie);

        return categorieMapper.toResponse(categorie);
    }

    @Transactional
    public void delete(Long evenementId, Long categorieId, Long userId, boolean admin) {

        CategorieBillet categorie = findCategorie(evenementId, categorieId);
        verifierProprietaire(categorie.getEvenement(), userId, admin);

        if (categorie.getEvenement().getStatut() != StatutEvenement.BROUILLON) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une categorie ne peut etre supprimee que si l'evenement est en brouillon");
        }

        categorieBilletRepository.delete(categorie);
    }

    // ---------- internal methods used by ReservationService / RemboursementService
    @Transactional
    public Map<Long, CategorieBillet> verrouiller(Collection<Long> ids, Long evenementId) {
        return categorieBilletRepository.findAllForUpdate(ids, evenementId).stream().collect(Collectors.toMap(CategorieBillet::getId, Function.identity()));
    }

    // checks the stock, then blocks the places
    @Transactional
    public void reserverPlaces(CategorieBillet categorie, int quantite) {
        if (quantite > categorie.placesDisponibles()) {
            throw new InsufficientStockException("Stock insuffisant pour la categorie " + categorie.getNom() + " : " + categorie.placesDisponibles() + " place(s) disponible(s)");
        }
        categorie.setPlacesReservees(categorie.getPlacesReservees() + quantite);
    }

    // gives the blocked places back
    @Transactional
    public void libererPlaces(CategorieBillet categorie, int quantite) {
        categorie.setPlacesReservees(Math.max(0, categorie.getPlacesReservees() - quantite));
    }

    // reserved -> sold
    @Transactional
    public void confirmerVente(CategorieBillet categorie, int quantite) {
        categorie.setPlacesReservees(Math.max(0, categorie.getPlacesReservees() - quantite));
        categorie.setPlacesVendues(categorie.getPlacesVendues() + quantite);
    }

    @Transactional
    public void annulerVente(CategorieBillet categorie, int quantite) {
        categorie.setPlacesVendues(Math.max(0, categorie.getPlacesVendues() - quantite));
    }

    // ---------- helpers ----------
    private Evenement findEvenement(Long evenementId) {
        return evenementRepository.findById(evenementId).orElseThrow(() -> new ResourceNotFoundException("Evenement introuvable : " + evenementId));
    }

    private CategorieBillet findCategorie(Long evenementId, Long categorieId) {
        return categorieBilletRepository.findByIdAndEvenementId(categorieId, evenementId).orElseThrow(() -> new ResourceNotFoundException("Categorie " + categorieId + " introuvable pour l'evenement " + evenementId));
    }

    private void verifierProprietaire(Evenement evenement, Long userId, boolean admin) {
        if (!admin && !evenement.getOrganisateur().getId().equals(userId)) {
            throw new ResourceNotFoundException("Evenement introuvable : " + evenement.getId());
        }
    }

    private void verifierModifiable(Evenement evenement) {
        if (evenement.getStatut() == StatutEvenement.ANNULE || evenement.getStatut() == StatutEvenement.TERMINE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un evenement annule ou termine ne peut plus etre modifie");
        }
    }

    private void verifierCapacite(Evenement evenement, long totalBillets) {
        if (totalBillets > evenement.getCapacite()) {
            throw new ValidationException("Le total des billets (" + totalBillets + ") depasse la capacite de l'evenement (" + evenement.getCapacite() + ")");
        }
    }
}