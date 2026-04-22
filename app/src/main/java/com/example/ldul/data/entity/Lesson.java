package com.example.ldul.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "lessons")
public class Lesson {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int levelId;
    public String title;
    public String content;
    public String videoUrl;

    public Lesson(int levelId, String title, String content, String videoUrl) {
        this.levelId = levelId;
        this.title = title;
        this.content = content;
        this.videoUrl = videoUrl;
    }
}