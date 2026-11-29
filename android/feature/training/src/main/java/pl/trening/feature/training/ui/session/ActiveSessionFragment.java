package pl.trening.feature.training.ui.session;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.ArrayList;
import java.util.List;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.model.ExerciseType;
import pl.trening.domain.training.usecase.SessionService.SetInput;
import pl.trening.domain.training.usecase.SessionView;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.DialogSetEditBinding;
import pl.trening.feature.training.databinding.FragmentActiveSessionBinding;
import pl.trening.feature.training.databinding.ItemExerciseBlockBinding;
import pl.trening.feature.training.databinding.ItemSetBinding;
import pl.trening.feature.training.ui.Formats;

/**
 * Ekran aktywnego treningu (T029). Akcją główną każdej serii jest „✓”: zapis podpowiedzianych wartości
 * jednym dotknięciem (SC-001). Dotknięcie opisu serii otwiera poprawkę faktycznego wykonania (FR-007).
 */
@AndroidEntryPoint
public final class ActiveSessionFragment extends Fragment {
    public static final String ARG_SCHEDULED_ID = "scheduledWorkoutId";
    public static final String ARG_START_NEW = "startNew";

    private FragmentActiveSessionBinding binding;
    private ActiveSessionViewModel viewModel;
    private CountDownTimer countdown;
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentActiveSessionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ActiveSessionViewModel.class);
        Bundle args = getArguments() == null ? new Bundle() : getArguments();
        // Także po odtworzeniu procesu: trwająca sesja jest wznawiana (edge case z spec.md)
        viewModel.open(args.getString(ARG_SCHEDULED_ID), args.getBoolean(ARG_START_NEW, false));
        if (savedInstanceState == null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        viewModel.view().observe(getViewLifecycleOwner(), this::render);
        viewModel.error().observe(getViewLifecycleOwner(), msg -> {
            binding.error.setVisibility(msg == null ? View.GONE : View.VISIBLE);
            binding.error.setText(msg);
        });
        viewModel.restEndsAt().observe(getViewLifecycleOwner(), this::showRest);
        viewModel.finished().observe(getViewLifecycleOwner(), done -> {
            if (done == null) {
                return;
            }
            Bundle summary = new Bundle();
            if (done.summary() != null) {
                summary.putLong(SessionSummaryFragment.ARG_DURATION, done.summary().durationMillis());
                summary.putDouble(SessionSummaryFragment.ARG_VOLUME, done.summary().volumeKg());
                summary.putInt(SessionSummaryFragment.ARG_SETS, done.summary().setCount());
                summary.putStringArrayList(SessionSummaryFragment.ARG_RECORDS, new ArrayList<>(done.recordLines()));
                NavHostFragment.findNavController(this).navigate(R.id.action_session_to_summary, summary);
            } else {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
        binding.addExercise.setOnClickListener(v -> pickExercise());
        binding.finish.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.session_finish_confirm)
                .setPositiveButton(R.string.session_finish, (d, w) -> viewModel.finish())
                .setNegativeButton(pl.trening.core.ui.R.string.action_back, null)
                .show());
        binding.abandon.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.session_abandon_confirm)
                .setMessage(R.string.session_abandon_message)
                .setPositiveButton(R.string.session_abandon, (d, w) -> viewModel.abandon())
                .setNegativeButton(pl.trening.core.ui.R.string.action_back, null)
                .show());
        binding.restStop.setOnClickListener(v -> viewModel.stopRest());
    }

    private void render(SessionView view) {
        binding.title.setText(view.title() != null ? view.title() : getString(R.string.session_free_title));
        binding.blocks.removeAllViews();
        binding.empty.setVisibility(view.exercises().isEmpty() ? View.VISIBLE : View.GONE);
        for (SessionView.ExerciseBlock block : view.exercises()) {
            ItemExerciseBlockBinding b = ItemExerciseBlockBinding.inflate(getLayoutInflater(), binding.blocks, true);
            b.name.setText((block.complete() ? "✓ " : "") + block.exercise().name());
            for (SessionView.SetRow row : block.sets()) {
                ItemSetBinding s = ItemSetBinding.inflate(getLayoutInflater(), b.sets, true);
                ExerciseType type = block.exercise().type();
                String text;
                if (row.done()) {
                    text = getString(R.string.session_set_done, row.setNumber(), Formats.set(type, row.logged().reps(),
                            row.logged().weightKg(), row.logged().durationSec(), row.logged().rir()));
                } else {
                    SetInput sug = row.suggestion();
                    text = getString(row.planned() != null ? R.string.session_set_planned : R.string.session_set_next,
                            row.setNumber(), Formats.set(type, sug.reps(), sug.weightKg(), sug.durationSec(), sug.rir()));
                }
                if (row.planned() != null && row.planned().amrap()) {
                    text += " " + getString(R.string.session_amrap);
                }
                s.text.setText(text);
                s.text.setAlpha(row.done() ? 0.7f : 1f);
                s.check.setVisibility(row.done() ? View.INVISIBLE : View.VISIBLE);
                s.check.setOnClickListener(v -> {
                    if (isComplete(type, row.suggestion())) {
                        viewModel.check(block, row);
                    } else {
                        editSet(block, row);
                    }
                });
                s.text.setOnClickListener(v -> editSet(block, row));
            }
        }
    }

    private static boolean isComplete(ExerciseType type, SetInput in) {
        return switch (type) {
            case WEIGHT -> in.reps() != null && in.weightKg() != null;
            case BODYWEIGHT -> in.reps() != null;
            case TIME -> in.durationSec() != null;
        };
    }

    /** Poprawka faktycznego wykonania: powtórzenia, ciężar lub czas, RIR (FR-007, decyzja 4b). */
    private void editSet(SessionView.ExerciseBlock block, SessionView.SetRow row) {
        SetInput base = row.done()
                ? new SetInput(row.logged().exerciseId(), row.logged().exerciseOrder(), row.logged().setNumber(),
                        row.logged().reps(), row.logged().weightKg(), row.logged().durationSec(), row.logged().rir(),
                        row.logged().note(), row.logged().plannedSetId())
                : row.suggestion();
        ExerciseType type = block.exercise().type();
        DialogSetEditBinding d = DialogSetEditBinding.inflate(getLayoutInflater());
        d.repsLayout.setVisibility(type == ExerciseType.TIME ? View.GONE : View.VISIBLE);
        d.durationLayout.setVisibility(type == ExerciseType.TIME ? View.VISIBLE : View.GONE);
        d.weightLayout.setHint(type == ExerciseType.BODYWEIGHT ? R.string.set_extra_weight : R.string.set_weight);
        d.reps.setText(base.reps() == null ? "" : String.valueOf(base.reps()));
        d.weight.setText(base.weightKg() == null ? "" : Formats.kg(base.weightKg()));
        d.duration.setText(base.durationSec() == null ? "" : String.valueOf(base.durationSec()));
        d.rir.setText(base.rir() == null ? "" : String.valueOf(base.rir()));
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.session_set_title, block.exercise().name(), row.setNumber()))
                .setView(d.getRoot())
                .setPositiveButton(pl.trening.core.ui.R.string.action_save, (dialog, w) -> viewModel.log(block, new SetInput(
                        base.exerciseId(), base.exerciseOrder(), base.setNumber(),
                        type == ExerciseType.TIME ? null : Formats.parseInt(d.reps.getText()),
                        Formats.parseDouble(d.weight.getText()),
                        type == ExerciseType.TIME ? Formats.parseInt(d.duration.getText()) : null,
                        Formats.parseInt(d.rir.getText()), base.note(), base.plannedSetId())))
                .setNegativeButton(pl.trening.core.ui.R.string.action_cancel, null)
                .show();
    }

    private void pickExercise() {
        viewModel.loadExercises(all -> {
            if (binding == null) {
                return;
            }
            List<Exercise> list = new ArrayList<>(all);
            CharSequence[] names = list.stream().map(Exercise::name).toArray(CharSequence[]::new);
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.session_add_exercise)
                    .setItems(names, (d, which) -> viewModel.addExercise(list.get(which).id()))
                    .show();
        });
    }

    private void showRest(Long endsAt) {
        if (countdown != null) {
            countdown.cancel();
            countdown = null;
        }
        long left = endsAt == null ? 0 : endsAt - System.currentTimeMillis();
        if (left <= 0) {
            binding.restBar.setVisibility(View.GONE);
            return;
        }
        binding.restBar.setVisibility(View.VISIBLE);
        countdown = new CountDownTimer(left, 500) {
            @Override public void onTick(long millis) {
                long sec = (millis + 999) / 1000;
                binding.restText.setText(getString(R.string.rest_left, sec / 60, sec % 60));
            }

            @Override public void onFinish() {
                binding.restText.setText(R.string.rest_finished);
            }
        }.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (countdown != null) {
            countdown.cancel();
        }
        binding = null;
    }
}
