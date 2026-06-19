package com.brightsso.identity.repository;

import com.brightsso.identity.domain.TenantBranding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TenantBrandingRepository extends JpaRepository<TenantBranding, UUID> {
}
