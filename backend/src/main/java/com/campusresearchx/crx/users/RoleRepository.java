package com.campusresearchx.crx.users;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(com.campusresearchx.crx.common.DomainEnums.AppRole name);
}
