package com.example.ldul.ui.lesson;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.example.ldul.data.entity.Lesson;
import com.example.ldul.databinding.FragmentLessonBinding;
import java.util.ArrayList;
import java.util.List;

public class LessonFragment extends Fragment {

    private FragmentLessonBinding binding;
    private LessonViewModel lessonViewModel;
    private int levelId;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        lessonViewModel = new ViewModelProvider(this).get(LessonViewModel.class);
        binding = FragmentLessonBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            levelId = getArguments().getInt("levelId");
        }

        lessonViewModel.getLessonByLevel(levelId).observe(getViewLifecycleOwner(), lesson -> {
            if (lesson != null) {
                binding.textLessonTitle.setText(lesson.title);
                binding.textLessonContent.setText(lesson.content);
            } else {
                insertDummyLessons();
            }
        });

        binding.buttonStartQuiz.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putInt("levelId", levelId);
            Navigation.findNavController(v).navigate(com.example.ldul.R.id.action_lesson_to_quiz, bundle);
        });
    }

    private void insertDummyLessons() {
        List<Lesson> lessons = new ArrayList<>();
        lessons.add(new Lesson(1, "Python Syntax & Print", 
            "Python is known for its readability. The most basic command is print(), which outputs text to the console.\n\nExample:\nprint(\"Hello, World!\")\n\nStrings must be enclosed in quotes.", ""));
        lessons.add(new Lesson(2, "Variables in Python", 
            "Variables are used to store data. In Python, you don't need to declare the type.\n\nExample:\nx = 5\nname = \"Alice\"\nprint(x)", ""));
        lessons.add(new Lesson(3, "Conditionals", 
            "Use if/elif/else to control flow. Condition blocks must end with a colon and use indentation.\n\nExample:\nif score >= 90:\n    print(\"A\")\nelse:\n    print(\"Keep practicing\")", ""));
        lessons.add(new Lesson(4, "Loops", 
            "Use for loops to iterate collections and while loops for conditional repetition.\n\nExample:\nfor i in range(3):\n    print(i)", ""));
        lessons.add(new Lesson(5, "Functions", 
            "Functions help you reuse logic. Use def, parameters, and return values.\n\nExample:\ndef add(a, b):\n    return a + b", ""));
        lessons.add(new Lesson(6, "Lists", 
            "Lists store ordered items. You can append, remove, and index into them.\n\nExample:\nnums = [1,2,3]\nnums.append(4)", ""));
        lessons.add(new Lesson(7, "Dictionaries", 
            "Dictionaries store key-value pairs.\n\nExample:\nstudent = {\"name\":\"Ari\", \"score\":92}\nprint(student[\"score\"])", ""));
        lessons.add(new Lesson(8, "File Handling", 
            "Use with open(...) for safe file operations.\n\nExample:\nwith open(\"notes.txt\", \"w\") as f:\n    f.write(\"hello\")", ""));
        lessons.add(new Lesson(9, "Object-Oriented Python", 
            "Classes bundle data and behavior.\n\nExample:\nclass Dog:\n    def __init__(self, name):\n        self.name = name", ""));
        lessons.add(new Lesson(10, "Problem Solving", 
            "Break problems into steps: input, process, output. Use helper functions and edge-case checks.", ""));
        lessonViewModel.insertLessons(lessons);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}