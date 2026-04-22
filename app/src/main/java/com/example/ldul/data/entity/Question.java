package com.example.ldul.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "questions")
public class Question {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int levelId;
    public String type; // "mcq" or "code"
    public String questionText;
    public String options; // JSON string for MCQs
    public String answer;
    public String expectedOutput; // For code problems

    public Question(int levelId, String type, String questionText, String options, String answer, String expectedOutput) {
        this.levelId = levelId;
        this.type = type;
        this.questionText = questionText;
        this.options = options;
        this.answer = answer;
        this.expectedOutput = expectedOutput;
    }
}