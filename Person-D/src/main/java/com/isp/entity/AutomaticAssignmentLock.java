package com.isp.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "automatic_assignment_lock")
public class AutomaticAssignmentLock {
    @Id
    private Integer id;

    protected AutomaticAssignmentLock() {
    }
}
