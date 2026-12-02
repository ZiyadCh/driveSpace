package ma.youcode.driveSpace.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ma.youcode.driveSpace.entities.Users;

public interface UsersRepository extends JpaRepository<Users, Long> {

  boolean existsByEmail(String email);

  boolean existsByEmailAndIdNot(String email, Long id);
}
