package pl.trening.feature.training.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.FragmentTrainingHomeBinding;

/**
 * Pierwsza wersja ekranu modułu: wybór wbudowanego planu i lista najbliższych treningów.
 * Pełny kalendarz, edycja planów i aktywny trening: T029, T048–T051.
 */
@AndroidEntryPoint
public final class TrainingHomeFragment extends Fragment {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d.MM", new Locale("pl", "PL"));

    private FragmentTrainingHomeBinding binding;
    private TrainingHomeViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTrainingHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(TrainingHomeViewModel.class);
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void render(TrainingHomeViewModel.State state) {
        binding.list.removeAllViews();
        binding.plans.removeAllViews();
        binding.error.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
        binding.error.setText(state.error());
        if (state.hasPlan()) {
            binding.header.setText(getString(R.string.training_active_plan, state.planName()));
            LocalDate today = LocalDate.now();
            for (TrainingHomeViewModel.CalendarRow row : state.calendar()) {
                TextView line = (TextView) getLayoutInflater().inflate(R.layout.item_calendar_row, binding.list, false);
                String text = getString(R.string.training_calendar_row, DAY.format(row.date()), row.workoutName(),
                        row.sessionIndex());
                if (row.done()) {
                    text = "✓ " + text;
                } else if (row.date().equals(today)) {
                    text = getString(R.string.training_today_prefix) + " " + text;
                }
                line.setText(text);
                binding.list.addView(line);
            }
        } else {
            binding.header.setText(R.string.training_choose_plan);
        }
        for (PlanTemplate t : state.templates()) {
            MaterialButton button = (MaterialButton) getLayoutInflater()
                    .inflate(R.layout.item_plan_button, binding.plans, false);
            button.setText(getString(R.string.training_start_plan_today, t.name()));
            button.setOnClickListener(v -> viewModel.activate(t.id()));
            binding.plans.addView(button);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
