package com.n11Bootcamp.user.service.repository;

import com.n11Bootcamp.user.service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}