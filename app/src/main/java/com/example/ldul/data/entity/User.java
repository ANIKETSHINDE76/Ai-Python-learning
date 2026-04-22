package com.example.ldul.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String email;
    public String supabaseUserId;
    public int streak;
    public int maxStreak;
    public long lastLoginDate;

    public User() {
        // Required by Room.
    }

    @Ignore
    public User(String name) {
        this(name, "", "");
    }

    @Ignore
    public User(String name, String email, String supabaseUserId) {
        this.name = name;
        this.email = email;
        this.supabaseUserId = supabaseUserId;
        this.streak = 0;
        this.maxStreak = 0;
        this.lastLoginDate = 0;
    }
}