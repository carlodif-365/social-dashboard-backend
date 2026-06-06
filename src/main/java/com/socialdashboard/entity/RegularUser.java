package com.socialdashboard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("USER")
@Getter @Setter @NoArgsConstructor
public class RegularUser extends User {

    private String website;
    private String location;

    @Column(name = "email_notifications")
    private boolean emailNotifications = true;

    @Column(name = "is_private")
    private boolean privateProfile = false;

    @Column(name = "posts_count")
    private int postsCount = 0;

    @Column(name = "followers_count")
    private int followersCount = 0;

    @Column(name = "following_count")
    private int followingCount = 0;

    @Override
    public String getDiscriminatorValue() { return "USER"; }
}
