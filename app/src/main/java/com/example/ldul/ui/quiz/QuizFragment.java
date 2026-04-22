package com.example.ldul.ui.quiz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.example.ldul.ai.GeminiChatService;
import com.example.ldul.data.entity.Question;
import com.example.ldul.databinding.FragmentQuizBinding;
import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

public class QuizFragment extends Fragment {

    private FragmentQuizBinding binding;
    private QuizViewModel quizViewModel;
    private List<Question> questionList = new ArrayList<>();
    private int currentQuestionIndex = 0;
    private int correctAnswers = 0;
    private int levelId;
    private GeminiChatService geminiChatService;
    private boolean awaitingNextAction = false;
    private boolean lastAnswerCorrect = false;
    private Question pendingQuestion;
    private String pendingSelectedAnswer = "";
    private String pendingCompilerOutput = "";
    private String pendingCompilerError = "";
    private boolean currentQuestionIsCompiler = false;
    private boolean questionsSnapshotLocked = false;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        quizViewModel = new ViewModelProvider(this).get(QuizViewModel.class);
        binding = FragmentQuizBinding.inflate(inflater, container, false);
        geminiChatService = new GeminiChatService();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            levelId = getArguments().getInt("levelId");
        }

        quizViewModel.getQuestionsByLevel(levelId).observe(getViewLifecycleOwner(), questions -> {
            if (questionsSnapshotLocked) {
                return;
            }
            if (questions != null && !questions.isEmpty()) {
                int take = Math.min(10, questions.size());
                questionList = new ArrayList<>(questions.subList(0, take));
                currentQuestionIndex = 0;
                correctAnswers = 0;
                questionsSnapshotLocked = true;
                displayQuestion();
            } else {
                showNoSupabaseQuestionsState();
            }
        });

        binding.buttonCheck.setOnClickListener(v -> checkAnswer());
        binding.buttonAiExplain.setOnClickListener(v -> onAiExplainTapped());
    }

    private void displayQuestion() {
        if (currentQuestionIndex < questionList.size()) {
            Question q = questionList.get(currentQuestionIndex);
            binding.textQuestion.setText(q.questionText);
            binding.progressQuiz.setProgress((int) (((float) (currentQuestionIndex + 1) / questionList.size()) * 100));
            binding.textQuizCounter.setText("Question " + (currentQuestionIndex + 1) + " / " + questionList.size());
            binding.cardAiExplanation.setVisibility(View.GONE);
            binding.progressAiExplanation.setVisibility(View.GONE);
            binding.textAiExplanation.setText("");
            currentQuestionIsCompiler = isCompilerQuestion(q);
            binding.layoutCompilerQuestion.setVisibility(currentQuestionIsCompiler ? View.VISIBLE : View.GONE);
            binding.radioGroupOptions.setVisibility(currentQuestionIsCompiler ? View.GONE : View.VISIBLE);
            binding.buttonCheck.setText(getString(currentQuestionIsCompiler
                    ? com.example.ldul.R.string.quiz_run_check
                    : com.example.ldul.R.string.quiz_check_answer));
            binding.buttonCheck.setEnabled(true);
            setOptionsEnabled(true);
            setCompilerEnabled(true);
            awaitingNextAction = false;
            lastAnswerCorrect = false;
            pendingQuestion = null;
            pendingSelectedAnswer = "";
            pendingCompilerOutput = "";
            pendingCompilerError = "";
            binding.editCompilerCode.setText("");
            binding.textCompilerOutput.setVisibility(View.GONE);
            binding.textCompilerOutput.setText("");

            if (!currentQuestionIsCompiler) {
                try {
                    JSONArray options = new JSONArray(q.options);
                    binding.option1.setText(options.getString(0));
                    binding.option2.setText(options.getString(1));
                    binding.option3.setText(options.getString(2));
                    binding.option4.setText(options.getString(3));
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            binding.radioGroupOptions.clearCheck();
        } else {
            finishQuiz();
        }
    }

    private void checkAnswer() {
        if (awaitingNextAction) {
            if (lastAnswerCorrect) {
                currentQuestionIndex++;
                displayQuestion();
            } else {
                awaitingNextAction = false;
                if (currentQuestionIsCompiler) {
                    binding.buttonCheck.setText(getString(com.example.ldul.R.string.quiz_run_check));
                    setCompilerEnabled(true);
                } else {
                    binding.buttonCheck.setText(getString(com.example.ldul.R.string.quiz_check_answer));
                    binding.radioGroupOptions.clearCheck();
                    setOptionsEnabled(true);
                }
            }
            return;
        }

        Question currentQuestion = questionList.get(currentQuestionIndex);
        if (isCompilerQuestion(currentQuestion)) {
            checkCompilerAnswer(currentQuestion);
            return;
        }

        int checkedId = binding.radioGroupOptions.getCheckedRadioButtonId();
        if (checkedId == -1) {
            Toast.makeText(getContext(), getString(com.example.ldul.R.string.quiz_select_answer), Toast.LENGTH_SHORT).show();
            return;
        }

        String selectedAnswer = "";
        if (checkedId == com.example.ldul.R.id.option_1) selectedAnswer = binding.option1.getText().toString();
        else if (checkedId == com.example.ldul.R.id.option_2) selectedAnswer = binding.option2.getText().toString();
        else if (checkedId == com.example.ldul.R.id.option_3) selectedAnswer = binding.option3.getText().toString();
        else if (checkedId == com.example.ldul.R.id.option_4) selectedAnswer = binding.option4.getText().toString();

        lastAnswerCorrect = selectedAnswer.equals(currentQuestion.answer);
        pendingQuestion = currentQuestion;
        pendingSelectedAnswer = selectedAnswer;
        pendingCompilerOutput = "";
        pendingCompilerError = "";
        if (lastAnswerCorrect) {
            Toast.makeText(getContext(), "Correct!", Toast.LENGTH_SHORT).show();
            correctAnswers++;
        } else {
            Toast.makeText(getContext(), "Wrong! Try again.", Toast.LENGTH_SHORT).show();
        }

        awaitingNextAction = true;
        binding.buttonCheck.setEnabled(true);
        setOptionsEnabled(false);
        binding.buttonCheck.setText(getString(lastAnswerCorrect
                ? com.example.ldul.R.string.quiz_next_question
                : com.example.ldul.R.string.quiz_try_again));
    }

    private void onAiExplainTapped() {
        if (!awaitingNextAction || pendingQuestion == null || pendingSelectedAnswer == null || pendingSelectedAnswer.trim().isEmpty()) {
            Toast.makeText(getContext(), getString(com.example.ldul.R.string.quiz_compiler_check_first), Toast.LENGTH_SHORT).show();
            return;
        }

        binding.cardAiExplanation.setVisibility(View.VISIBLE);
        binding.progressAiExplanation.setVisibility(View.VISIBLE);
        binding.textAiExplanation.setText("");
        requestAutoExplanation(pendingQuestion, pendingSelectedAnswer, lastAnswerCorrect);
    }

    private void requestAutoExplanation(Question question, String selectedAnswer, boolean isCorrect) {
        List<String> history = new ArrayList<>();
        String prompt = buildAutoExplainPrompt(question, selectedAnswer, isCorrect);
        geminiChatService.askAsync(history, prompt, new GeminiChatService.Callback() {
            @Override
            public void onSuccess(String text) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    showExplanationText(isCorrect, text, question, selectedAnswer);
                    binding.progressAiExplanation.setVisibility(View.GONE);
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    String fallback = buildFallbackExplanation(question, selectedAnswer, isCorrect);
                    showExplanationText(isCorrect, fallback, question, selectedAnswer);
                    binding.progressAiExplanation.setVisibility(View.GONE);
                });
            }
        });
    }

    private String buildAutoExplainPrompt(Question question, String selectedAnswer, boolean isCorrect) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Question type: ").append(question.type).append("\n");
        prompt.append("Question: ").append(question.questionText).append("\n");
        prompt.append("Correct answer: ").append(question.answer).append("\n");
        prompt.append("Learner answer: ").append(selectedAnswer).append("\n");
        prompt.append("Result: ").append(isCorrect ? "correct" : "wrong").append("\n");
        if (question.expectedOutput != null && !question.expectedOutput.trim().isEmpty()) {
            prompt.append("Expected output/context: ").append(question.expectedOutput).append("\n");
        }
        if (isCompilerQuestion(question)) {
            if (pendingCompilerOutput != null && !pendingCompilerOutput.isEmpty()) {
                prompt.append("Program output: ").append(pendingCompilerOutput).append("\n");
            }
            if (pendingCompilerError != null && !pendingCompilerError.isEmpty()) {
                prompt.append("Program error: ").append(pendingCompilerError).append("\n");
            }
        }
        prompt.append("Give a short beginner-friendly explanation (2-4 lines). ");
        prompt.append("If wrong, explain why and show how to think correctly.");
        return prompt.toString();
    }

    private String buildFallbackExplanation(Question question, String selectedAnswer, boolean isCorrect) {
        if (isCorrect) {
            return "Your answer is correct. \"" + selectedAnswer + "\" matches the expected answer. Good pattern recognition.";
        }
        return "Your answer \"" + selectedAnswer + "\" is not correct for this question. The correct answer is \""
                + question.answer + "\". Compare keywords and syntax carefully before selecting.";
    }

    private void showExplanationText(boolean isCorrect, String explanation, Question question, String selectedAnswer) {
        String prefix = getString(isCorrect
                ? com.example.ldul.R.string.quiz_explain_prefix_correct
                : com.example.ldul.R.string.quiz_explain_prefix_wrong);
        String text = prefix + "\n\n" + explanation;
        if (!isCorrect) {
            text += "\n\nCorrect answer: " + question.answer;
        }
        binding.textAiExplanation.setText(text);
    }

    private void setOptionsEnabled(boolean enabled) {
        binding.option1.setEnabled(enabled);
        binding.option2.setEnabled(enabled);
        binding.option3.setEnabled(enabled);
        binding.option4.setEnabled(enabled);
    }

    private void setCompilerEnabled(boolean enabled) {
        binding.editCompilerCode.setEnabled(enabled);
    }

    private boolean isCompilerQuestion(Question question) {
        return question != null && question.type != null && question.type.trim().equalsIgnoreCase("compiler");
    }

    private void checkCompilerAnswer(Question currentQuestion) {
        String code = binding.editCompilerCode.getText() == null ? "" : binding.editCompilerCode.getText().toString();
        if (code.trim().isEmpty()) {
            Toast.makeText(getContext(), getString(com.example.ldul.R.string.quiz_write_code), Toast.LENGTH_SHORT).show();
            return;
        }

        ExecutionResult executionResult = runCompilerCode(code);
        String stdout = normalizeOutput(executionResult.stdout);
        String expected = normalizeOutput(currentQuestion.expectedOutput);
        pendingCompilerOutput = stdout;
        pendingCompilerError = executionResult.stderr == null ? "" : executionResult.stderr.trim();

        StringBuilder runtimeText = new StringBuilder();
        runtimeText.append("Output: ").append(stdout.isEmpty() ? "<empty>" : stdout);
        if (!pendingCompilerError.isEmpty()) {
            runtimeText.append("\n\nError:\n").append(pendingCompilerError);
        }
        binding.textCompilerOutput.setVisibility(View.VISIBLE);
        binding.textCompilerOutput.setText(runtimeText.toString());

        lastAnswerCorrect = !expected.isEmpty() && stdout.equals(expected) && pendingCompilerError.isEmpty();
        pendingQuestion = currentQuestion;
        pendingSelectedAnswer = code;

        if (lastAnswerCorrect) {
            Toast.makeText(getContext(), "Correct!", Toast.LENGTH_SHORT).show();
            correctAnswers++;
        } else {
            Toast.makeText(getContext(), "Wrong! Try again.", Toast.LENGTH_SHORT).show();
        }

        awaitingNextAction = true;
        binding.buttonCheck.setEnabled(true);
        setCompilerEnabled(false);
        binding.buttonCheck.setText(getString(lastAnswerCorrect
                ? com.example.ldul.R.string.quiz_next_question
                : com.example.ldul.R.string.quiz_try_again));
    }

    private String normalizeOutput(String value) {
        if (value == null) return "";
        return value.replace("\r\n", "\n").replace("\r", "\n").trim();
    }

    private ExecutionResult runCompilerCode(String code) {
        try {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(requireContext().getApplicationContext()));
            }
            Python py = Python.getInstance();
            PyObject module = py.getModule("compiler_engine");
            PyObject resultObj = module.callAttr("run_user_code", code);
            List<PyObject> outputs = resultObj.asList();
            String out = outputs.get(0).toString();
            String err = outputs.get(1).toString();
            return new ExecutionResult(out == null ? "" : out, err == null ? "" : err);
        } catch (Exception e) {
            return new ExecutionResult("", e.getMessage() == null ? "Execution failure" : e.getMessage());
        }
    }

    private static class ExecutionResult {
        final String stdout;
        final String stderr;

        ExecutionResult(String stdout, String stderr) {
            this.stdout = stdout;
            this.stderr = stderr;
        }
    }

    private void finishQuiz() {
        quizViewModel.unlockNextLevel(levelId);
        String badge;
        float ratio = questionList.isEmpty() ? 0f : (float) correctAnswers / questionList.size();
        if (ratio >= 0.9f) badge = "Perfect Lesson!";
        else if (ratio >= 0.7f) badge = "Great Work!";
        else badge = "Lesson Complete";

        Toast.makeText(getContext(), badge + "  " + correctAnswers + "/" + questionList.size(), Toast.LENGTH_LONG).show();
        Navigation.findNavController(requireView()).navigate(com.example.ldul.R.id.navigation_home);
    }

    private void showNoSupabaseQuestionsState() {
        questionList = new ArrayList<>();
        questionsSnapshotLocked = false;
        binding.textQuestion.setText("No questions synced for this level. Go Home and tap Refresh Questions.");
        binding.textQuizCounter.setText("Question 0 / 0");
        binding.progressQuiz.setProgress(0);
        binding.radioGroupOptions.setVisibility(View.GONE);
        binding.layoutCompilerQuestion.setVisibility(View.GONE);
        binding.cardAiExplanation.setVisibility(View.GONE);
        binding.buttonAiExplain.setVisibility(View.GONE);
        binding.buttonCheck.setEnabled(false);
    }

    private void insertDummyQuestions() {
        List<Question> questions = buildQuestionsForLevel(levelId);
        quizViewModel.insertQuestions(questions);
    }

    private List<Question> buildQuestionsForLevel(int levelId) {
        List<Question> questions = new ArrayList<>();
        switch (levelId) {
            case 1:
                addQ(questions, levelId, "mcq", "Which function prints text in Python?", "print()", "", "echo()", "print()", "printf()", "write()");
                addQ(questions, levelId, "code", "Output of: print('Hi')", "Hi", "Hi", "Hi", "hi", "None", "Error");
                addQ(questions, levelId, "mcq", "Strings are usually wrapped in:", "Quotes", "", "Brackets", "Quotes", "Commas", "Pipes");
                addQ(questions, levelId, "code", "Choose valid print syntax", "print(\"Hello\")", "", "print[\"Hello\"]", "print(\"Hello\")", "print: '\"Hello\"'", "echo(\"Hello\")");
                addQ(questions, levelId, "mcq", "Python is known for:", "Readable syntax", "", "Complex punctuation", "Readable syntax", "Strict semicolons", "No indentation");
                addQ(questions, levelId, "code", "Output of: print(2 + 3)", "5", "5", "23", "5", "2+3", "Error");
                break;
            case 2:
                addQ(questions, levelId, "mcq", "Create variable x with value 5", "x = 5", "", "int x = 5", "x = 5", "x := 5", "number x = 5");
                addQ(questions, levelId, "code", "Output of: x = 10\nprint(x)", "10", "10", "x", "10", "0", "Error");
                addQ(questions, levelId, "mcq", "Which is a valid variable name?", "student_name", "", "2name", "student-name", "student_name", "class");
                addQ(questions, levelId, "code", "Output of: a=2\nb=3\nprint(a*b)", "6", "6", "5", "6", "23", "Error");
                addQ(questions, levelId, "mcq", "Python variable types are:", "Dynamic", "", "Fixed before use", "Dynamic", "Only integers", "Only strings");
                addQ(questions, levelId, "code", "Best way to assign two vars", "a, b = 1, 2", "", "a = 1, b = 2", "a, b = 1, 2", "int a=1; int b=2", "set a b 1 2");
                break;
            case 3:
                addQ(questions, levelId, "mcq", "Conditional keyword in Python", "if", "", "when", "if", "case", "switch");
                addQ(questions, levelId, "code", "Complete: if x > 0 __", ":", "", ":", ";", "then", "=>");
                addQ(questions, levelId, "mcq", "Fallback block keyword", "else", "", "otherwise", "elif", "else", "default");
                addQ(questions, levelId, "code", "Which is valid?", "if n % 2 == 0:\n    print('even')", "", "if n % 2 = 0: print('even')", "if n % 2 == 0:\n    print('even')", "if (n % 2 == 0) print('even')", "if n % 2 == 0 then print('even')");
                addQ(questions, levelId, "mcq", "elif means:", "Else if", "", "End if", "Else if", "Error if", "Early if");
                addQ(questions, levelId, "code", "Output: x=3\nif x>5:\n print('A')\nelse:\n print('B')", "B", "B", "A", "B", "AB", "Error");
                break;
            case 4:
                addQ(questions, levelId, "mcq", "Loop over range 0..4", "for i in range(5)", "", "for i to 5", "for i in range(5)", "foreach i in 5", "loop i < 5");
                addQ(questions, levelId, "code", "Output count: for i in range(3): print(i)", "3 lines", "0\n1\n2", "2 lines", "3 lines", "1 line", "Error");
                addQ(questions, levelId, "mcq", "Loop while condition true", "while", "", "loop", "while", "repeat", "for");
                addQ(questions, levelId, "code", "Keyword to stop loop immediately", "break", "", "stop", "continue", "break", "exitloop");
                addQ(questions, levelId, "mcq", "Keyword to skip current iteration", "continue", "", "skip", "continue", "pass", "next");
                addQ(questions, levelId, "code", "Output: sum=0\nfor i in range(1,4): sum+=i\nprint(sum)", "6", "6", "5", "6", "7", "Error");
                break;
            case 5:
                addQ(questions, levelId, "mcq", "Function definition keyword", "def", "", "function", "def", "fn", "lambda");
                addQ(questions, levelId, "code", "Return value keyword", "return", "", "yield", "return", "send", "give");
                addQ(questions, levelId, "mcq", "Call function greet", "greet()", "", "call greet", "greet()", "greet[]", "run greet()");
                addQ(questions, levelId, "code", "Output: def add(a,b): return a+b\nprint(add(2,3))", "5", "5", "23", "5", "2", "Error");
                addQ(questions, levelId, "mcq", "Function parameters are:", "Inputs", "", "Outputs", "Inputs", "Comments", "Loops");
                addQ(questions, levelId, "code", "Valid function header", "def area(r):", "", "function area(r):", "def area(r):", "def area[r]:", "area def(r):");
                break;
            case 6:
                addQ(questions, levelId, "mcq", "List literal uses", "Square brackets", "", "Curly braces", "Square brackets", "Parentheses only", "Quotes");
                addQ(questions, levelId, "code", "Output: nums=[10,20,30]\nprint(nums[1])", "20", "20", "10", "20", "30", "Error");
                addQ(questions, levelId, "mcq", "Add item to list", "append", "", "add", "append", "push", "insertEnd");
                addQ(questions, levelId, "code", "Length of list a", "len(a)", "", "size(a)", "length(a)", "len(a)", "count(a)");
                addQ(questions, levelId, "mcq", "First index in Python list", "0", "", "1", "0", "-1", "Depends on size");
                addQ(questions, levelId, "code", "Output: a=[1,2]\na.append(3)\nprint(a)", "[1, 2, 3]", "[1, 2, 3]", "[3, 1, 2]", "[1, 2]", "Error", "[1, 2, 3]");
                break;
            case 7:
                addQ(questions, levelId, "mcq", "Dictionary stores", "Key-value pairs", "", "Only keys", "Only values", "Key-value pairs", "Indexes only");
                addQ(questions, levelId, "code", "Access score in d={'score':90}", "d['score']", "", "d.score", "d('score')", "d['score']", "d->score");
                addQ(questions, levelId, "mcq", "Dictionary literal uses", "Curly braces", "", "Square brackets", "Curly braces", "Parentheses", "Angle brackets");
                addQ(questions, levelId, "code", "Add city key", "d['city'] = 'Pune'", "", "d.add('city','Pune')", "d['city'] = 'Pune'", "d.city = Pune", "put d city Pune");
                addQ(questions, levelId, "mcq", "Method to get all keys", "keys()", "", "getkeys()", "keys()", "allKeys()", "listKeys");
                addQ(questions, levelId, "code", "Output: d={'a':1,'b':2}\nprint(d['a']+d['b'])", "3", "3", "12", "3", "1", "Error");
                break;
            case 8:
                addQ(questions, levelId, "mcq", "Safest way to open files", "with open(...) as f", "", "open then forget close", "with open(...) as f", "file.open only", "readfile()");
                addQ(questions, levelId, "code", "Mode for writing text file", "w", "", "r", "rw", "w", "a+");
                addQ(questions, levelId, "mcq", "Mode to append", "a", "", "w", "x", "a", "r");
                addQ(questions, levelId, "code", "Read full file from f", "f.read()", "", "f.readlineall()", "f.read()", "read(f)", "f.get()");
                addQ(questions, levelId, "mcq", "with block auto closes file", "True", "", "True", "False", "Only in Windows", "Only for write");
                addQ(questions, levelId, "code", "Best mode to read existing text", "r", "", "w", "a", "r", "x");
                break;
            case 9:
                addQ(questions, levelId, "mcq", "Create class in Python", "class Dog:", "", "new class Dog", "class Dog:", "class=Dog", "Dog class:");
                addQ(questions, levelId, "code", "Constructor method", "__init__", "", "init", "constructor", "__init__", "self");
                addQ(questions, levelId, "mcq", "self refers to", "Current object", "", "Class name", "Current object", "Parent class", "Memory address only");
                addQ(questions, levelId, "code", "Create object d from Dog", "d = Dog()", "", "Dog d = Dog()", "d = new Dog()", "d = Dog()", "object d Dog()");
                addQ(questions, levelId, "mcq", "Method inside class needs first param", "self", "", "this", "self", "obj", "me");
                addQ(questions, levelId, "code", "Access object field name", "dog.name", "", "dog->name", "dog.name", "dog[name]", "name(dog)");
                break;
            default:
                addQ(questions, levelId, "mcq", "Best first step in problem solving", "Understand input/output", "", "Write code immediately", "Understand input/output", "Avoid examples", "Skip constraints");
                addQ(questions, levelId, "code", "For sum from 1..n, best complexity approach", "Formula or loop once", "", "Nested loops", "Formula or loop once", "Recursion without base", "Sort first");
                addQ(questions, levelId, "mcq", "Edge case means", "Special boundary input", "", "Any random input", "Special boundary input", "Syntax error", "Runtime only");
                addQ(questions, levelId, "code", "Which test set is strongest?", "Normal + edge + invalid", "", "One happy path", "Normal + edge + invalid", "Only large input", "No tests needed");
                addQ(questions, levelId, "mcq", "Time complexity of single pass loop", "O(n)", "", "O(1)", "O(log n)", "O(n)", "O(n^2)");
                addQ(questions, levelId, "code", "If input may be empty, you should", "Handle empty before processing", "", "Ignore it", "Handle empty before processing", "Force crash", "Convert to int always");
                break;
        }

        addCommonLogicQuestions(questions, levelId);

        return questions;
    }

    private void addCommonLogicQuestions(List<Question> questions, int levelId) {
        addQ(questions, levelId, "logic", "If you solve 3 problems/day, how many in 7 days?", "21", "", "18", "20", "21", "24");
        addQ(questions, levelId, "logic", "You scored 8/10. Percentage?", "80%", "", "70%", "75%", "80%", "85%");
        addQ(questions, levelId, "logic", "Best debug strategy", "Reproduce, isolate, fix, retest", "", "Change random lines", "Reproduce, isolate, fix, retest", "Delete error output", "Restart device only");
        addQ(questions, levelId, "logic", "Which habit improves coding fastest?", "Daily deliberate practice", "", "Rare long sessions", "Copy only", "Daily deliberate practice", "Avoid feedback");
    }

    private void addQ(List<Question> questions,
                      int levelId,
                      String type,
                      String questionText,
                      String answer,
                      String expectedOutput,
                      String option1,
                      String option2,
                      String option3,
                      String option4) {
        JSONArray options = new JSONArray();
        options.put(option1);
        options.put(option2);
        options.put(option3);
        options.put(option4);
        questions.add(new Question(levelId, type, questionText, options.toString(), answer, expectedOutput));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
