/*
package com.eventpro.service;

import com.eventpro.dto.category_billet.CategorieBilletRequestDTO;
import com.eventpro.dto.category_billet.CategorieBilletResponseDTO;
import com.eventpro.entity.CategorieBillet;
import com.eventpro.entity.Evenement;
import com.eventpro.entity.Organisateur;
import com.eventpro.enums.StatutEvenement;
import com.eventpro.exception.InsufficientStockException;
import com.eventpro.exception.ResourceNotFoundException;
import com.eventpro.exception.ValidationException;
import com.eventpro.mapper.CategorieBilletMapper;
import com.eventpro.repository.CategorieBilletRepository;
import com.eventpro.repository.EvenementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CategorieBilletServiceTest {

    private static final Long OWNER_ID = 5L;
    private static final Long OTHER_ID = 9L;

    @Mock CategorieBilletRepository categorieRepository;
    @Mock EvenementRepository evenementRepository;
    @Mock CategorieBilletMapper mapper;

    CategorieBilletService service;
    CategorieBilletResponseDTO response = mock(CategorieBilletResponseDTO.class);

    @BeforeEach
    void setUp() {
        service = new CategorieBilletService(categorieRepository, evenementRepository, mapper);
        when(mapper.toResponse(any())).thenReturn(response);
        when(categorieRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    // ---------- helpers ----------
    private Evenement evenement(StatutEvenement statut) {
        Organisateur owner = mock(Organisateur.class);
        when(owner.getId()).thenReturn(OWNER_ID);
        Evenement e = mock(Evenement.class);
        when(e.getId()).thenReturn(1L);
        when(e.getOrganisateur()).thenReturn(owner);
        when(e.getStatut()).thenReturn(statut);
        when(e.getCapacite()).thenReturn(100);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        return e;
    }

    private CategorieBilletRequestDTO request(String nom, int quantiteTotal) {
        CategorieBilletRequestDTO dto = mock(CategorieBilletRequestDTO.class);
        when(dto.nom()).thenReturn(nom);
        when(dto.quantiteTotal()).thenReturn(quantiteTotal);
        return dto;
    }

    private CategorieBillet categorie(Evenement event) {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.getId()).thenReturn(10L);
        when(c.getNom()).thenReturn("VIP");
        when(c.getEvenement()).thenReturn(event);
        when(c.getQuantiteTotal()).thenReturn(30);
        when(c.getPlacesReservees()).thenReturn(0);
        when(c.getPlacesVendues()).thenReturn(0);
        when(categorieRepository.findByIdAndEvenementId(10L, 1L)).thenReturn(Optional.of(c));
        return c;
    }

    private void assertConflict(Throwable t) {
        assertThat(t).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) t).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ---------- create ----------
    @Test
    void create_byOwner_ok() {
        Evenement e = evenement(StatutEvenement.BROUILLON);
        CategorieBilletRequestDTO dto = request("VIP", 20);
        CategorieBillet entity = new CategorieBillet();
        when(mapper.toEntity(dto)).thenReturn(entity);
        when(categorieRepository.totalQuantite(1L)).thenReturn(30L);

        assertThat(service.create(1L, dto, OWNER_ID, false)).isSameAs(response);
        assertThat(entity.getEvenement()).isSameAs(e);
    }

    @Test
    void create_byOtherOrganizer_notFound() {
        evenement(StatutEvenement.BROUILLON);

        assertThatThrownBy(() -> service.create(1L, request("VIP", 20), OTHER_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(categorieRepository, never()).save(any());
    }

    @Test
    void create_byAdmin_ok() {
        evenement(StatutEvenement.BROUILLON);
        CategorieBilletRequestDTO dto = request("VIP", 20);
        when(mapper.toEntity(dto)).thenReturn(new CategorieBillet());
        when(categorieRepository.totalQuantite(1L)).thenReturn(0L);

        assertThat(service.create(1L, dto, OTHER_ID, true)).isSameAs(response);
    }

    @Test
    void create_unknownEvent_notFound() {
        when(evenementRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, request("VIP", 20), OWNER_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_cancelledEvent_conflict() {
        evenement(StatutEvenement.ANNULE);

        assertThatThrownBy(() -> service.create(1L, request("VIP", 20), OWNER_ID, false))
                .satisfies(this::assertConflict);
    }

    @Test
    void create_duplicateName_conflict() {
        evenement(StatutEvenement.BROUILLON);
        when(categorieRepository.existsByNomIgnoreCaseAndEvenementId("VIP", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, request(" VIP ", 20), OWNER_ID, false))
                .satisfies(this::assertConflict);
    }

    @Test
    void create_overCapacity_fails() {
        evenement(StatutEvenement.BROUILLON);
        when(categorieRepository.totalQuantite(1L)).thenReturn(90L);

        assertThatThrownBy(() -> service.create(1L, request("VIP", 20), OWNER_ID, false))
                .isInstanceOf(ValidationException.class);
    }

    // ---------- read ----------
    @Test
    void findByEvenement_ok() {
        evenement(StatutEvenement.BROUILLON);
        when(categorieRepository.findByEvenementId(1L)).thenReturn(List.of());
        when(mapper.toResponseList(any())).thenReturn(List.of(response));

        assertThat(service.findByEvenement(1L)).containsExactly(response);
    }

    @Test
    void findOne_unknownCategory_notFound() {
        when(categorieRepository.findByIdAndEvenementId(10L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findOne(1L, 10L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findOne_ok() {
        categorie(evenement(StatutEvenement.PUBLIE));

        assertThat(service.findOne(1L, 10L)).isSameAs(response);
    }

    // ---------- update ----------
    @Test
    void update_byOwner_ok() {
        CategorieBillet c = categorie(evenement(StatutEvenement.BROUILLON));
        CategorieBilletRequestDTO dto = request("VIP", 40);
        when(categorieRepository.totalQuantite(1L)).thenReturn(30L);

        service.update(1L, 10L, dto, OWNER_ID, false);

        verify(mapper).updateEntity(dto, c);
    }

    @Test
    void update_byOtherOrganizer_notFound() {
        categorie(evenement(StatutEvenement.BROUILLON));

        assertThatThrownBy(() -> service.update(1L, 10L, request("VIP", 40), OTHER_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(mapper, never()).updateEntity(any(), any());
    }

    @Test
    void update_duplicateName_conflict() {
        categorie(evenement(StatutEvenement.BROUILLON));
        when(categorieRepository.existsByNomIgnoreCaseAndEvenementIdAndIdNot("VIP", 1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, 10L, request("VIP", 40), OWNER_ID, false))
                .satisfies(this::assertConflict);
    }

    @Test
    void update_quantityBelowAlreadyUsedPlaces_fails() {
        CategorieBillet c = categorie(evenement(StatutEvenement.PUBLIE));
        when(c.getPlacesReservees()).thenReturn(3);
        when(c.getPlacesVendues()).thenReturn(4);

        assertThatThrownBy(() -> service.update(1L, 10L, request("VIP", 5), OWNER_ID, false))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void update_overCapacity_fails() {
        categorie(evenement(StatutEvenement.BROUILLON));
        when(categorieRepository.totalQuantite(1L)).thenReturn(90L);

        assertThatThrownBy(() -> service.update(1L, 10L, request("VIP", 80), OWNER_ID, false))
                .isInstanceOf(ValidationException.class);
    }

    // ---------- delete ----------
    @Test
    void delete_draftByOwner_deletes() {
        CategorieBillet c = categorie(evenement(StatutEvenement.BROUILLON));

        service.delete(1L, 10L, OWNER_ID, false);

        verify(categorieRepository).delete(c);
    }

    @Test
    void delete_byOtherOrganizer_notFound() {
        categorie(evenement(StatutEvenement.BROUILLON));

        assertThatThrownBy(() -> service.delete(1L, 10L, OTHER_ID, false))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(categorieRepository, never()).delete(any());
    }

    @Test
    void delete_publishedEvent_conflict() {
        categorie(evenement(StatutEvenement.PUBLIE));

        assertThatThrownBy(() -> service.delete(1L, 10L, OWNER_ID, false))
                .satisfies(this::assertConflict);
    }

    // ---------- stock operations ----------
    @Test
    void verrouiller_returnsMapById() {
        CategorieBillet c = categorie(evenement(StatutEvenement.PUBLIE));
        when(categorieRepository.findAllForUpdate(any(), eq(1L))).thenReturn(List.of(c));

        Map<Long, CategorieBillet> result = service.verrouiller(List.of(10L), 1L);

        assertThat(result).containsEntry(10L, c);
    }

    @Test
    void reserverPlaces_enoughStock_blocksPlaces() {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.placesDisponibles()).thenReturn(10);
        when(c.getPlacesReservees()).thenReturn(1);

        service.reserverPlaces(c, 3);

        verify(c).setPlacesReservees(4);
    }

    @Test
    void reserverPlaces_notEnoughStock_fails() {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.getNom()).thenReturn("VIP");
        when(c.placesDisponibles()).thenReturn(2);

        assertThatThrownBy(() -> service.reserverPlaces(c, 5))
                .isInstanceOf(InsufficientStockException.class);
        verify(c, never()).setPlacesReservees(anyInt());
    }

    @Test
    void libererPlaces_neverGoesBelowZero() {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.getPlacesReservees()).thenReturn(2);

        service.libererPlaces(c, 5);

        verify(c).setPlacesReservees(0);
    }

    @Test
    void confirmerVente_movesFromReservedToSold() {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.getPlacesReservees()).thenReturn(5);
        when(c.getPlacesVendues()).thenReturn(1);

        service.confirmerVente(c, 3);

        verify(c).setPlacesReservees(2);
        verify(c).setPlacesVendues(4);
    }

    @Test
    void annulerVente_neverGoesBelowZero() {
        CategorieBillet c = mock(CategorieBillet.class);
        when(c.getPlacesVendues()).thenReturn(2);

        service.annulerVente(c, 5);

        verify(c).setPlacesVendues(0);
    }
}*/
