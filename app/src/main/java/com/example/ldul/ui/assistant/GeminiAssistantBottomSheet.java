package com.example.ldul.ui.assistant;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.ldul.R;
import com.example.ldul.ai.GeminiChatService;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;

public class GeminiAssistantBottomSheet extends BottomSheetDialogFragment {

    private TextView transcriptView;
    private TextInputEditText inputView;
    private MaterialButton sendButton;
    private ProgressBar progressBar;

    private final List<String> history = new ArrayList<>();
    private final GeminiChatService chatService = new GeminiChatService();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_ai_assistant, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        transcriptView = view.findViewById(R.id.text_ai_transcript);
        inputView = view.findViewById(R.id.input_ai_question);
        sendButton = view.findViewById(R.id.button_ai_send);
        progressBar = view.findViewById(R.id.progress_ai);

        appendLine("AI", getString(R.string.ai_greeting));

        sendButton.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String question = inputView.getText() == null ? "" : inputView.getText().toString().trim();
        if (TextUtils.isEmpty(question)) {
            return;
        }

        if (!chatService.hasApiKey()) {
            Toast.makeText(requireContext(), getString(R.string.ai_missing_api_key), Toast.LENGTH_SHORT).show();
            return;
        }

        appendLine("You", question);
        inputView.setText("");
        setLoading(true);

        chatService.askAsync(history, question, new GeminiChatService.Callback() {
            @Override
            public void onSuccess(String text) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    appendLine("AI", text);
                    history.add("Learner: " + question);
                    history.add("Assistant: " + text);
                    if (history.size() > 10) {
                        history.subList(0, history.size() - 10).clear();
                    }
                    setLoading(false);
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    appendLine("AI", getString(R.string.ai_error_generic) + "\n" + message);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    Log.e("AI", message);
                    setLoading(false);
                });
            }
        });
    }

    private void appendLine(String who, String text) {
        String previous = transcriptView.getText() == null ? "" : transcriptView.getText().toString();
        String merged = previous + (previous.isEmpty() ? "" : "\n\n") + who + ": " + text;
        transcriptView.setText(merged);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        sendButton.setEnabled(!loading);
    }
}
