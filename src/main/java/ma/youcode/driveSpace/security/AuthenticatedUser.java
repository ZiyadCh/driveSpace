package ma.youcode.driveSpace.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import ma.youcode.driveSpace.entities.Users;
import ma.youcode.driveSpace.enums.Role;

public class AuthenticatedUser implements UserDetails {

  private final Long id;
  private final String email;
  private final String password;
  private final Role role;
  private final boolean actif;

  public AuthenticatedUser(Users user) {
    this.id = user.getId();
    this.email = user.getEmail();
    this.password = user.getPassword();
    this.role = user.getRole();
    this.actif = user.isActif();
  }

  public Long getId() {
    return id;
  }

  public Role getRole() {
    return role;
  }

  public Long getConductorId() {
    return role == Role.CONDUCTEUR ? id : null;
  }

  public Long getPassengerId() {
    return role == Role.PASSAGER ? id : null;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
  }

  @Override
  public String getPassword() {
    return password;
  }

  @Override
  public String getUsername() {
    return email;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return actif;
  }
}
