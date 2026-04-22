package com.example.ldul.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "levels")
public class Level {
    @PrimaryKey
    public int id;
    public String title;
    public String difficulty;
    public boolean unlocked;

    public Level(int id, String title, String difficulty, boolean unlocked) {
        this.id = id;
        this.title = title;
        this.difficulty = difficulty;
        this.unlocked = unlocked;
    }
}