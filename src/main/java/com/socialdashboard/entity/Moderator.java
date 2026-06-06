package com.socialdashboard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@DiscriminatorValue("MODERATOR")
@Getter @Setter @NoArgsConstructor
public class Moderator extends User {

    @Column(name = "assigned_area")
    private String assignedArea;

    @Column(name = "moderator_since")
    private LocalDateTime moderatorSince;

    @Column(name = "actions_count")
    private int actionsCount = 0;

    @Column(name = "internal_notes", length = 1000)
    private String internalNotes;

    @Override
    public String getDiscriminatorValue() { return "MODERATOR"; }
}
