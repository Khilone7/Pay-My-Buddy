package com.pay_my_buddy.repository;

import com.pay_my_buddy.repository.entity.User;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for User entities providing lookup by username and email.
 * <p>
 * Exposes convenience methods used for uniqueness checks and authentication.
 */
@Repository
public interface UserRepository extends CrudRepository<User,Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

}
