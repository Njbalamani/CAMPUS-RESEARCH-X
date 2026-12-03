package com.campusresearchx.crx.departments;

import com.campusresearchx.crx.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "departments", uniqueConstraints = {
        @UniqueConstraint(columnNames = "code"),
        @UniqueConstraint(columnNames = "name")
})
public class Department extends BaseEntity {

    @Column(nullable = false)
    public String name;

    @Column(nullable = false, length = 20)
    public String code;

    @Column(length = 2000)
    public String description;

    public String email;

    public String phone;

    public String headOfDepartment;

    public boolean active = true;
}
