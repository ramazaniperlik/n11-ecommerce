package com.n11Bootcamp.user.service.repository;

import com.n11Bootcamp.user.service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
}