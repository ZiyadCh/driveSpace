package ma.youcode.driveSpace.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ma.youcode.driveSpace.entities.Users;
import ma.youcode.driveSpace.repository.UsersRepository;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

  private final UsersRepository usersRepository;

  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    Users user = usersRepository.findByEmailIgnoreCase(email)
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

    return new AuthenticatedUser(user);
  }

  public UserDetails loadUserById(Long id) {
    Users user = usersRepository.findById(id)
        .orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + id));

    return new AuthenticatedUser(user);
  }
}
