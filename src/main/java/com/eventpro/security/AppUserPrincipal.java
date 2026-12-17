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
//
//    // NO @Override: UserDetails has no getId(), this is your own method
//    public Long getId() {
//        return user.getId();
//    }
//
//    public boolean isAdmin() {
//        return getAuthorities().stream()
//                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
//    }
//
//    @Override
//    public String getUsername() {
//        return user.getEmail();          // was getNom(): the login is the email
//    }
//
//    @Override
//    public String getPassword() {
//        return user.getMotDePasse();     // must be a BCrypt hash
//    }
//
//    @Override
//    public boolean isEnabled() {
//        return user.isActif();
//    }
//
//    @Override
//    public Collection<? extends GrantedAuthority> getAuthorities() {
//        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
//    }
//}