package com.nabakids.marketing.content;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ApprovalEventRepository extends JpaRepository<ApprovalEvent, UUID> {}
