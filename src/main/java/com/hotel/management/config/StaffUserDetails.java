package com.hotel.management.config;

import com.hotel.management.entity.Staff;
import com.hotel.management.enums.StaffStatus;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class StaffUserDetails implements UserDetails {
    private final Long id;
    private final String username;
    private final String password;
    private final String name;
    private final String role;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    public StaffUserDetails(Staff staff){
        this.id = staff.getId();
        this.username = staff.getUsername();
        this.password = staff.getPassword();
        this.name = staff.getName();
        this.role = staff.getRole();
        this.enabled = staff.getStatus() == StaffStatus.ACTIVE;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + staff.getRole()));
    }


    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean isAccountNonExpired() {return true;}
    @Override
    public boolean isAccountNonLocked() {return true;}
    @Override
    public boolean isCredentialsNonExpired() {return true;}
}
