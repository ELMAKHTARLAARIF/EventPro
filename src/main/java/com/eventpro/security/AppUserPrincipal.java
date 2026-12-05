//package com.eventpro.security;
//
//import com.eventpro.entity.User;
//import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.core.authority.SimpleGrantedAuthority;
//import org.springframework.security.core.userdetails.UserDetails;
//
//import java.util.Collection;
//import java.util.List;
//
//public class AppUserPrincipal implements UserDetails {
//
//    private final User user;
//
//    public AppUserPrincipal(User user) {
//        this.user = user;
//    }
//    @Override
//    public String getUsername(){return user.getNom();}
//    @Override
//    public String getPassword(){return user.getMotDePasse();}
//    @Override
//    public boolean isEnabled(){return user.isActif();}
//
//    @Override
//
//    public Collection<? extends GrantedAuthority> getAuthorities(){
//        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
//    }
//}