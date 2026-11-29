package pl.trening.feature.training.ui.plan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputType;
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

/** Wprowadzenie po wyborze planu: maksy głównych bojów, od których liczona jest progresja, i data startu. */
@AndroidEntryPoint
public final class ActivatePlanFragment extends Fragment {
    public static final String ARG_TEMPLATE_ID = "templateId";
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("pl", "PL"));

    private FragmentActivatePlanBinding binding;
    private ActivatePlanViewModel viewModel;
    private final Map<String, TextInputEditText> fields = new LinkedHashMap<>();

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
            Map<String, Double> maxes = new HashMap<>();
            fields.forEach((id, f) -> {
                Double kg = Formats.parseDouble(f.getText());
                if (kg != null) {
                    maxes.put(id, kg);
                }
            });
            viewModel.start(maxes);
        });
    }

    private void render(ActivatePlanViewModel.State state) {
        binding.title.setText(state.template().name());
        binding.description.setText(state.template().description());
        binding.description.setVisibility(state.template().description() == null ? View.GONE : View.VISIBLE);
        binding.replaceWarning.setVisibility(state.replacesActive() ? View.VISIBLE : View.GONE);
        binding.maxesHeader.setText(state.lifts().isEmpty() ? R.string.activate_no_maxes : R.string.activate_maxes);
        binding.maxes.removeAllViews();
        fields.clear();
        for (PlanService.MainLift lift : state.lifts()) {
            TextInputLayout layout = new TextInputLayout(requireContext());
            layout.setHint(getString(R.string.activate_max_hint, lift.name()));
            TextInputEditText input = new TextInputEditText(layout.getContext());
            input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            if (lift.trainingMaxKg() != null) {
                input.setText(Formats.kg(lift.trainingMaxKg()));
            }
            layout.addView(input);
            ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Math.round(8 * getResources().getDisplayMetrics().density);
            binding.maxes.addView(layout, lp);
            fields.put(lift.exerciseId(), input);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
