package com.campusresearchx.crx.users;

import com.campusresearchx.crx.common.DomainEnums.AppRole;

public final class RoleSeeder {

    private RoleSeeder() {
    }

    public static void seed(RoleRepository roleRepository) {
        for (AppRole role : AppRole.values()) {
            if (roleRepository.findByName(role).isEmpty()) {
                Role entity = new Role();
                entity.name = role;
                entity.description = switch (role) {
                    case SUPER_ADMIN -> "Full platform administration and audit access";
                    case RESEARCH_DIRECTOR -> "Approves projects, grants and research strategy";
                    case RESEARCH_COORDINATOR -> "Coordinates researchers, projects and operations";
                    case FACULTY_RESEARCHER -> "Creates research records and publications";
                    case PRINCIPAL_INVESTIGATOR -> "Leads funded projects and milestones";
                    case FINANCE_OFFICER -> "Approves budgets, disbursements and expenses";
                    case EXTERNAL_RESEARCH_COLLABORATOR -> "Participates in approved collaborations";
                };
                roleRepository.save(entity);
            }
        }
    }
}
