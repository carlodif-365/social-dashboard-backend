package com.socialdashboard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("ADMIN")
@Getter @Setter @NoArgsConstructor
public class Admin extends User {

    public enum AccessLevel { STANDARD, SUPER }

    @Column(name = "access_level")
    @Enumerated(EnumType.STRING)
    private AccessLevel accessLevel = AccessLevel.STANDARD;

    private String department;

    @Column(name = "is_contactable")
    private boolean contactable = false;

    @Override
    public String getDiscriminatorValue() { return "ADMIN"; }
}
