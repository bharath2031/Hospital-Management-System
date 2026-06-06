package com.hospital.repository;

import com.hospital.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findBySystemId(String systemId);
    boolean existsBySystemId(String systemId);
    List<User> findByRole(User.Role role);
    List<User> findByRoleAndIsActiveTrue(User.Role role);
}
