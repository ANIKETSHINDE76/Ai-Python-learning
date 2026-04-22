package com.example.ldul.ui.compiler;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.example.ldul.databinding.FragmentCompilerBinding;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class CompilerFragment extends Fragment {

    private FragmentCompilerBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCompilerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.buttonRun.setOnClickListener(v -> {
            String code = binding.editCode.getText().toString();
            if (code.trim().isEmpty()) {
                binding.textOutput.setText("Please enter some code.");
                binding.textTip.setText("Tip: Start with print(\"Hello\")");
                return;
            }

            List<String> issues = validateSyntax(code);
            if (!issues.isEmpty()) {
                binding.textOutput.setText("Syntax check failed:\n- " + joinLines(issues));
                binding.textTip.setText("Tip: Check indentation, colons after blocks, and matching brackets.");
                return;
            }

            runCodeLocally(code);
        });
    }

    private void runCodeLocally(String code) {
        binding.textOutput.setText("Running...");
        binding.textTip.setText("Tip: Executing code locally...");
        binding.buttonRun.setEnabled(false);

        try {
            if (!Python.isStarted()) {
                Python.start(new AndroidPlatform(requireContext().getApplicationContext()));
            }

            Python py = Python.getInstance();
            PyObject module = py.getModule("compiler_engine");
            PyObject resultObj = module.callAttr("run_user_code", code);
            List<PyObject> outputs = resultObj.asList();
            String stdout = outputs.get(0).toString().trim();
            String stderr = outputs.get(1).toString().trim();

            if (!stderr.isEmpty()) {
                binding.textOutput.setText(stderr);
                binding.textTip.setText(buildErrorTip(stderr));
            } else if (!stdout.isEmpty()) {
                binding.textOutput.setText(stdout);
                binding.textTip.setText(buildPositiveTip(code));
            } else {
                binding.textOutput.setText("Program executed successfully with no output.");
                binding.textTip.setText("Tip: Use print(...) to inspect variable values.");
            }
        } catch (Exception e) {
            binding.textOutput.setText("Compiler engine error: " + e.getMessage());
            binding.textTip.setText("Tip: Restart the app and try a simple script first.");
        } finally {
            binding.buttonRun.setEnabled(true);
        }
    }

    private List<String> validateSyntax(String code) {
        List<String> issues = new ArrayList<>();
        Deque<Character> stack = new ArrayDeque<>();
        int lineNum = 0;

        String[] lines = code.split("\\n");
        for (String rawLine : lines) {
            lineNum++;
            String line = rawLine.replace("\t", "    ");
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

            if (line.startsWith(" ")) {
                int spaces = line.length() - line.stripLeading().length();
                if (spaces % 4 != 0) {
                    issues.add("Line " + lineNum + ": indentation should be multiples of 4 spaces.");
                }
            }

            if (trimmed.matches("^(if|elif|else|for|while|def|class|try|except|finally)\\b.*") && !trimmed.endsWith(":")) {
                issues.add("Line " + lineNum + ": block statements should end with ':'");
            }

            for (char c : line.toCharArray()) {
                if (c == '(' || c == '[' || c == '{') stack.push(c);
                if (c == ')' || c == ']' || c == '}') {
                    if (stack.isEmpty()) {
                        issues.add("Line " + lineNum + ": unmatched closing bracket.");
                        break;
                    }
                    char open = stack.pop();
                    if ((open == '(' && c != ')') || (open == '[' && c != ']') || (open == '{' && c != '}')) {
                        issues.add("Line " + lineNum + ": mismatched brackets.");
                        break;
                    }
                }
            }
        }

        if (!stack.isEmpty()) {
            issues.add("Unclosed bracket found in code.");
        }

        return issues;
    }

    private String buildErrorTip(String error) {
        String lower = error.toLowerCase();
        if (lower.contains("indentationerror")) return "Tip: Use consistent 4-space indentation in blocks.";
        if (lower.contains("syntaxerror")) return "Tip: Check missing colon, quote, or bracket near the highlighted line.";
        if (lower.contains("nameerror")) return "Tip: You may be using a variable before defining it.";
        if (lower.contains("typeerror")) return "Tip: Check data types before operations (e.g., string + int).";
        if (lower.contains("zerodivisionerror")) return "Tip: Add a condition before division to avoid dividing by zero.";
        if (lower.contains("module not found")) return "Tip: Install packages in Chaquopy if your script imports external modules.";
        return "Tip: Read the error line carefully and verify nearby syntax and variable names.";
    }

    private String buildPositiveTip(String code) {
        if (code.contains("for ") || code.contains("while ")) return "Great! You are practicing loops.";
        if (code.contains("def ")) return "Nice! You are using functions.";
        if (code.contains("if ")) return "Good work! Your condition flow looks active.";
        return "Good run. Try adding one more test case input next.";
    }

    private String joinLines(List<String> lines) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) builder.append("\n- ");
            builder.append(lines.get(i));
        }
        return builder.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}