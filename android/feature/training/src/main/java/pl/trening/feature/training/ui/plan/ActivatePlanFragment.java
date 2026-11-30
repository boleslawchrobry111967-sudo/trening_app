package pl.trening.feature.training.ui.plan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import pl.trening.domain.training.model.Exercise;
import pl.trening.domain.training.usecase.PlanDraft;
import pl.trening.feature.training.databinding.ItemDraftExerciseBinding;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import pl.trening.domain.training.usecase.PlanService;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.FragmentActivatePlanBinding;
import pl.trening.feature.training.ui.Formats;

/**
 * Wprowadzenie po wyborze planu. Krok 1: data startu i maksy głównych bojów (FR-006e).
 * Krok 2: ćwiczenia w każdym treningu z zamianą, usunięciem i zmianą serii (FR-006g).
 */
@AndroidEntryPoint
public final class ActivatePlanFragment extends Fragment {
    public static final String ARG_TEMPLATE_ID = "templateId";
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("pl", "PL"));

    private FragmentActivatePlanBinding binding;
    private ActivatePlanViewModel viewModel;
    private final Map<String, TextInputEditText> fields = new LinkedHashMap<>();
    private int renderedVersion = -1;
    private OnBackPressedCallback backToMaxes;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentActivatePlanBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ActivatePlanViewModel.class);
        viewModel.load(requireArguments().getString(ARG_TEMPLATE_ID));
        viewModel.state().observe(getViewLifecycleOwner(), this::render);
        viewModel.startDate().observe(getViewLifecycleOwner(), d -> binding.date.setText(
                d.equals(LocalDate.now()) ? getString(R.string.activate_today, DAY.format(d)) : DAY.format(d)));
        viewModel.error().observe(getViewLifecycleOwner(), msg -> {
            binding.error.setVisibility(msg == null ? View.GONE : View.VISIBLE);
            binding.error.setText(msg);
        });
        viewModel.done().observe(getViewLifecycleOwner(), ok -> {
            if (Boolean.TRUE.equals(ok)) {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
        binding.date.setOnClickListener(v -> {
            LocalDate d = viewModel.startDate().getValue();
            new DatePickerDialog(requireContext(), (p, y, m, day) -> viewModel.setStartDate(LocalDate.of(y, m + 1, day)),
                    d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
        });
        binding.start.setOnClickListener(v -> {
            ActivatePlanViewModel.State st = viewModel.state().getValue();
            if (st == null) {
                return;
            }
            if (st.step() == 1) {
                viewModel.next(typedMaxes());
            } else {
                viewModel.start();
            }
        });
        binding.back.setOnClickListener(v -> viewModel.back());
        backToMaxes = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                viewModel.back();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backToMaxes);
    }

    private Map<String, Double> typedMaxes() {
        Map<String, Double> maxes = new HashMap<>();
        fields.forEach((id, f) -> {
            Double kg = Formats.parseDouble(f.getText());
            if (kg != null) {
                maxes.put(id, kg);
            }
        });
        return maxes;
    }

    private void render(ActivatePlanViewModel.State state) {
        if (state.version() == renderedVersion) {
            return;
        }
        renderedVersion = state.version();
        binding.title.setText(state.template().name());
        binding.description.setText(state.template().description());
        binding.description.setVisibility(state.template().description() == null ? View.GONE : View.VISIBLE);
        binding.replaceWarning.setVisibility(state.replacesActive() ? View.VISIBLE : View.GONE);
        boolean step2 = state.step() == 2;
        binding.stepLabel.setText(step2 ? R.string.activate_step2 : R.string.activate_step1);
        binding.step1.setVisibility(step2 ? View.GONE : View.VISIBLE);
        binding.step2.setVisibility(step2 ? View.VISIBLE : View.GONE);
        binding.back.setVisibility(step2 ? View.VISIBLE : View.GONE);
        binding.start.setText(step2 ? R.string.activate_start : R.string.activate_next);
        backToMaxes.setEnabled(step2);
        if (step2) {
            renderDraft(state);
        } else {
            renderMaxes(state);
        }
    }

    private void renderMaxes(ActivatePlanViewModel.State state) {
        binding.maxesHeader.setText(state.lifts().isEmpty() ? R.string.activate_no_maxes : R.string.activate_maxes);
        binding.maxes.removeAllViews();
        fields.clear();
        for (PlanService.MainLift lift : state.lifts()) {
            TextInputLayout layout = new TextInputLayout(requireContext());
            layout.setHint(getString(R.string.activate_max_hint, lift.name()));
            TextInputEditText input = new TextInputEditText(layout.getContext());
            input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            Double max = viewModel.maxFor(lift);
            if (max != null) {
                input.setText(Formats.kg(max));
            }
            layout.addView(input);
            binding.maxes.addView(layout, marginParams(8));
            fields.put(lift.exerciseId(), input);
        }
    }

    private void renderDraft(ActivatePlanViewModel.State state) {
        binding.workouts.removeAllViews();
        PlanDraft draft = state.draft();
        for (int w = 0; w < draft.workouts().size(); w++) {
            PlanDraft.DraftWorkout workout = draft.workouts().get(w);
            TextView header = new TextView(requireContext());
            header.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
            header.setText(workout.changed()
                    ? workout.name() + " · " + getString(R.string.draft_changed) : workout.name());
            binding.workouts.addView(header, marginParams(20));
            for (int e = 0; e < workout.exercises().size(); e++) {
                final int wi = w;
                final int ei = e;
                PlanDraft.DraftExercise ex = workout.exercises().get(e);
                ItemDraftExerciseBinding item = ItemDraftExerciseBinding.inflate(getLayoutInflater(), binding.workouts, false);
                item.name.setText((e + 1) + ". " + ex.name());
                item.sets.setText(draft.summary(w, e));
                item.replace.setOnClickListener(v -> pickExercise(state, wi, ei));
                item.editSets.setOnClickListener(v -> editSets(draft, wi, ei));
                item.remove.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                        .setMessage(getString(R.string.draft_remove_confirm, ex.name(), workout.name()))
                        .setPositiveButton(R.string.draft_remove, (d, which) -> viewModel.remove(wi, ei))
                        .setNegativeButton(R.string.draft_cancel, null)
                        .show());
                binding.workouts.addView(item.getRoot());
            }
        }
    }

    /** Lista ćwiczeń z wyszukiwarką; ćwiczenia z tej samej partii mięśni na górze. */
    private void pickExercise(ActivatePlanViewModel.State state, int w, int e) {
        PlanDraft.DraftExercise current = state.draft().exercise(w, e);
        Exercise currentEx = null;
        for (Exercise x : state.library()) {
            if (x.id().equals(current.exerciseId())) {
                currentEx = x;
            }
        }
        List<Pick> picks = new ArrayList<>();
        final Exercise cur = currentEx;
        for (Exercise x : state.library()) {
            if (!x.id().equals(current.exerciseId()) && cur != null && x.muscleGroup() == cur.muscleGroup()) {
                picks.add(new Pick(x));
            }
        }
        for (Exercise x : state.library()) {
            if (!x.id().equals(current.exerciseId()) && (cur == null || x.muscleGroup() != cur.muscleGroup())) {
                picks.add(new Pick(x));
            }
        }
        ArrayAdapter<Pick> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, picks);
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        box.setPadding(pad, dp(8), pad, 0);
        EditText search = new EditText(requireContext());
        search.setHint(R.string.draft_search);
        search.setSingleLine(true);
        box.addView(search);
        ListView list = new ListView(requireContext());
        list.setAdapter(adapter);
        box.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.draft_pick_title, current.name()))
                .setView(box)
                .setNegativeButton(R.string.draft_cancel, null)
                .create();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { adapter.getFilter().filter(s); }
            @Override public void afterTextChanged(Editable s) { }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            Pick pick = adapter.getItem(position);
            if (pick != null) {
                viewModel.replace(w, e, pick.exercise);
            }
            dialog.dismiss();
        });
        dialog.show();
    }

    /** Edycja sesji progresji: jedna linia na sesję w krótkim zapisie (3×5 @80% RIR2). */
    private void editSets(PlanDraft draft, int w, int e) {
        PlanDraft.DraftExercise ex = draft.exercise(w, e);
        boolean linear = ex.progression() instanceof pl.trening.domain.training.model.Progression.Linear;
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(24);
        box.setPadding(pad, dp(8), pad, 0);
        TextView help = new TextView(requireContext());
        help.setText(linear ? getString(R.string.draft_sets_help) + "\n" + getString(R.string.draft_linear_note)
                : getString(R.string.draft_sets_help));
        box.addView(help);
        LinearLayout lines = new LinearLayout(requireContext());
        lines.setOrientation(LinearLayout.VERTICAL);
        box.addView(lines);
        List<TextInputEditText> inputs = new ArrayList<>();
        for (String line : draft.sessionLines(w, e)) {
            addSessionField(lines, inputs, line);
        }
        if (!linear) {
            MaterialButton add = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            add.setText(R.string.draft_add_session);
            add.setOnClickListener(v -> addSessionField(lines, inputs,
                    inputs.isEmpty() ? "" : String.valueOf(inputs.get(inputs.size() - 1).getText())));
            box.addView(add);
        }
        TextView errorView = new TextView(requireContext());
        errorView.setTextColor(binding.error.getCurrentTextColor());
        errorView.setVisibility(View.GONE);
        box.addView(errorView);
        android.widget.ScrollView scroll = new android.widget.ScrollView(requireContext());
        scroll.addView(box);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.draft_sets_title, ex.name()))
                .setView(scroll)
                .setPositiveButton(R.string.draft_save, null)
                .setNegativeButton(R.string.draft_cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            List<String> texts = new ArrayList<>();
            for (TextInputEditText in : inputs) {
                texts.add(in.getText() == null ? "" : in.getText().toString());
            }
            String err = viewModel.setSessions(w, e, texts);
            if (err == null) {
                dialog.dismiss();
            } else {
                errorView.setText(err);
                errorView.setVisibility(View.VISIBLE);
            }
        }));
        dialog.show();
    }

    private void addSessionField(LinearLayout parent, List<TextInputEditText> inputs, String text) {
        TextInputLayout layout = new TextInputLayout(requireContext());
        layout.setHint(getString(R.string.draft_session, inputs.size() + 1));
        TextInputEditText input = new TextInputEditText(layout.getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setText(text);
        layout.addView(input);
        parent.addView(layout, marginParams(8));
        inputs.add(input);
    }

    private ViewGroup.MarginLayoutParams marginParams(int topDp) {
        ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        return lp;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Pozycja listy zamiany; filtr ArrayAdaptera szuka po nazwie. */
    private static final class Pick {
        final Exercise exercise;

        Pick(Exercise exercise) {
            this.exercise = exercise;
        }

        @Override
        public String toString() {
            return exercise.name();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        renderedVersion = -1;
    }
}
