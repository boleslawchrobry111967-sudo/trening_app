package pl.trening.feature.training.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import pl.trening.domain.training.model.PlanTemplate;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.FragmentTrainingHomeBinding;
import pl.trening.feature.training.ui.calendar.ScheduledWorkoutFragment;
import pl.trening.feature.training.ui.plan.ActivatePlanFragment;
import pl.trening.feature.training.ui.session.ActiveSessionFragment;

/**
 * Pierwsza wersja ekranu modułu: wybór wbudowanego planu i lista najbliższych treningów.
 * Pełny kalendarz, edycja planów i aktywny trening: T029, T048–T051.
 */
@AndroidEntryPoint
public final class TrainingHomeFragment extends Fragment {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d.MM", new Locale("pl", "PL"));

    private FragmentTrainingHomeBinding binding;
    private TrainingHomeViewModel viewModel;
    private String exportTemplateId;
    private final ActivityResultLauncher<String[]> openJson =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    viewModel.importFromFile(uri);
                }
            });
    private final ActivityResultLauncher<String> saveJson =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null && exportTemplateId != null) {
                    viewModel.exportToFile(exportTemplateId, uri);
                }
            });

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
        binding.continueSession.setOnClickListener(v -> openSession(null, false));
        // Storage Access Framework: bez uprawnień do plików, użytkownik sam wybiera plik (T049)
        binding.importPlan.setOnClickListener(v -> openJson.launch(new String[] {"application/json", "text/*",
                "application/octet-stream"}));
        viewModel.notice().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null) {
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
            }
        });
        binding.startFree.setOnClickListener(v -> openSession(null, true));
        // Lista najbliższych treningów domyślnie zwinięta (FR-006f)
        binding.upcomingToggle.setOnClickListener(v -> {
            viewModel.setUpcomingExpanded(!viewModel.isUpcomingExpanded());
            showUpcoming(viewModel.isUpcomingExpanded());
        });
        binding.openCalendar.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_calendar));
    }

    private void showUpcoming(boolean expanded) {
        binding.list.setVisibility(expanded ? View.VISIBLE : View.GONE);
        binding.upcomingToggle.setText(expanded ? R.string.training_upcoming_hide : R.string.training_upcoming_show);
    }

    private void openSession(String scheduledWorkoutId, boolean startNew) {
        Bundle args = new Bundle();
        args.putString(ActiveSessionFragment.ARG_SCHEDULED_ID, scheduledWorkoutId);
        args.putBoolean(ActiveSessionFragment.ARG_START_NEW, startNew);
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_session, args);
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
        binding.continueSession.setVisibility(state.sessionInProgress() ? View.VISIBLE : View.GONE);
        boolean canStartToday = !state.sessionInProgress() && state.todayId() != null;
        binding.startToday.setVisibility(canStartToday ? View.VISIBLE : View.GONE);
        if (canStartToday) {
            binding.startToday.setText(getString(R.string.training_start_today, state.todayName()));
            binding.startToday.setOnClickListener(v -> openSession(state.todayId(), true));
        }
        binding.startFree.setVisibility(state.sessionInProgress() ? View.GONE : View.VISIBLE);
        if (state.hasPlan()) {
            binding.header.setText(getString(R.string.training_active_plan, state.planName()));
            binding.openCalendar.setVisibility(View.VISIBLE);
            binding.upcomingToggle.setVisibility(state.calendar().isEmpty() ? View.GONE : View.VISIBLE);
            showUpcoming(viewModel.isUpcomingExpanded());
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
                line.setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putString(ScheduledWorkoutFragment.ARG_ID, row.scheduledId());
                    NavHostFragment.findNavController(this).navigate(R.id.action_home_to_scheduled, args);
                });
                binding.list.addView(line);
            }
        } else {
            binding.header.setText(R.string.training_choose_plan);
            binding.openCalendar.setVisibility(View.GONE);
            binding.upcomingToggle.setVisibility(View.GONE);
            binding.list.setVisibility(View.GONE);
        }
        for (PlanTemplate t : state.templates()) {
            MaterialButton button = (MaterialButton) getLayoutInflater()
                    .inflate(R.layout.item_plan_button, binding.plans, false);
            button.setText(getString(R.string.training_start_plan_today, t.name()));
            button.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putString(ActivatePlanFragment.ARG_TEMPLATE_ID, t.id());
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_activate, args);
            });
            button.setOnLongClickListener(v -> {
                exportTemplateId = t.id();
                saveJson.launch(t.name().replaceAll("[^\\p{L}\\p{N}]+", "_") + ".json");
                return true;
            });
            binding.plans.addView(button);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
