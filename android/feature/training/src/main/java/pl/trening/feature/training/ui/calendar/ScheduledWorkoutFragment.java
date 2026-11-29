package pl.trening.feature.training.ui.calendar;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.model.PlannedSet;
import pl.trening.domain.training.model.ScheduledStatus;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.DialogSetEditBinding;
import pl.trening.feature.training.databinding.FragmentScheduledWorkoutBinding;
import pl.trening.feature.training.databinding.ItemExerciseBlockBinding;
import pl.trening.feature.training.ui.Formats;
import pl.trening.feature.training.ui.session.ActiveSessionFragment;

/**
 * Trening z kalendarza: zaplanowane serie (dotknięcie = ręczna poprawka, której progresja nie nadpisze),
 * przeniesienie na inny dzień (kolejne zachowują odstępy) i start treningu.
 */
@AndroidEntryPoint
public final class ScheduledWorkoutFragment extends Fragment {
    public static final String ARG_ID = "scheduledWorkoutId";
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("pl", "PL"));

    private FragmentScheduledWorkoutBinding binding;
    private ScheduledWorkoutViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentScheduledWorkoutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ScheduledWorkoutViewModel.class);
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
        viewModel.load(requireArguments().getString(ARG_ID));
    }

    private void render(ScheduledWorkoutViewModel.State state) {
        binding.error.setVisibility(state.error() == null ? View.GONE : View.VISIBLE);
        binding.error.setText(state.error());
        if (state.scheduled() == null) {
            return;
        }
        boolean done = state.scheduled().status() == ScheduledStatus.DONE;
        binding.title.setText(getString(R.string.scheduled_title, state.workoutName(),
                state.scheduled().sessionIndex()));
        binding.date.setText((done ? "✓ " : "") + DAY.format(state.scheduled().date()));
        binding.start.setVisibility(state.canStart() ? View.VISIBLE : View.GONE);
        binding.start.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString(ActiveSessionFragment.ARG_SCHEDULED_ID, state.scheduled().id());
            args.putBoolean(ActiveSessionFragment.ARG_START_NEW, true);
            NavHostFragment.findNavController(this).navigate(R.id.action_scheduled_to_session, args);
        });
        binding.move.setVisibility(done ? View.GONE : View.VISIBLE);
        binding.move.setOnClickListener(v -> pickDate(state.scheduled().date()));
        binding.exercises.removeAllViews();
        for (ScheduledWorkoutViewModel.ExerciseSets ex : state.exercises()) {
            ItemExerciseBlockBinding b = ItemExerciseBlockBinding.inflate(getLayoutInflater(), binding.exercises, true);
            b.name.setText(ex.exercise().name());
            for (PlannedSet p : ex.sets()) {
                TextView line = (TextView) getLayoutInflater().inflate(R.layout.item_calendar_row, b.sets, false);
                String text = p.setNumber() + ". " + Formats.set(ex.exercise().type(), p.reps(), p.weightKg(),
                        p.durationSec(), p.rir());
                if (p.amrap()) {
                    text += " " + getString(R.string.session_amrap);
                }
                if (p.manuallyEdited()) {
                    text += " ✎";
                }
                line.setText(text);
                if (!done && ex.exercise().type() != ExerciseType.TIME) {
                    line.setOnClickListener(v -> editSet(ex.exercise().name(), ex.exercise().type(), p));
                }
                b.sets.addView(line);
            }
        }
    }

    private void pickDate(LocalDate current) {
        new DatePickerDialog(requireContext(), (picker, y, m, d) -> viewModel.move(LocalDate.of(y, m + 1, d)),
                current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }

    /** Ręczna poprawka zaplanowanej serii (FR-006a): powtórzenia, ciężar, RIR. */
    private void editSet(String exerciseName, ExerciseType type, PlannedSet p) {
        DialogSetEditBinding d = DialogSetEditBinding.inflate(getLayoutInflater());
        d.durationLayout.setVisibility(View.GONE);
        d.weightLayout.setHint(type == ExerciseType.BODYWEIGHT ? R.string.set_extra_weight : R.string.set_weight);
        d.reps.setText(p.reps() == null ? "" : String.valueOf(p.reps()));
        d.weight.setText(p.weightKg() == null ? "" : Formats.kg(p.weightKg()));
        d.rir.setText(p.rir() == null ? "" : String.valueOf(p.rir()));
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.session_set_title, exerciseName, p.setNumber()))
                .setMessage(R.string.scheduled_edit_hint)
                .setView(d.getRoot())
                .setPositiveButton(pl.trening.core.ui.R.string.action_save, (dialog, w) -> viewModel.editSet(p.id(),
                        Formats.parseInt(d.reps.getText()), Formats.parseDouble(d.weight.getText()),
                        Formats.parseInt(d.rir.getText())))
                .setNegativeButton(pl.trening.core.ui.R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
