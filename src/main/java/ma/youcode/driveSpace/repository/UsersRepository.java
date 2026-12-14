package ma.youcode.driveSpace.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ma.youcode.driveSpace.entities.Users;

public interface UsersRepository extends JpaRepository<Users, Long> {

  Optional<Users> findByEmail(String email);

  Optional<Users> findByEmailIgnoreCase(String email);

  boolean existsByEmail(String email);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByEmailAndIdNot(String email, Long id);
}
