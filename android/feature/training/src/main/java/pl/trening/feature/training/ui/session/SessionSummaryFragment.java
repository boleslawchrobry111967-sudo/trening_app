package pl.trening.feature.training.ui.session;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import java.util.ArrayList;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.FragmentSessionSummaryBinding;
import pl.trening.feature.training.ui.Formats;

/** Podsumowanie po treningu: czas, objętość, liczba serii i nowe rekordy (T031, FR-010). */
public final class SessionSummaryFragment extends Fragment {
    static final String ARG_DURATION = "durationMillis";
    static final String ARG_VOLUME = "volumeKg";
    static final String ARG_SETS = "setCount";
    static final String ARG_RECORDS = "records";

    private FragmentSessionSummaryBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSessionSummaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle a = requireArguments();
        binding.duration.setText(getString(R.string.summary_duration, Formats.duration(a.getLong(ARG_DURATION))));
        binding.volume.setText(getString(R.string.summary_volume, Formats.kg(a.getDouble(ARG_VOLUME))));
        binding.sets.setText(getString(R.string.summary_sets, a.getInt(ARG_SETS)));
        ArrayList<String> records = a.getStringArrayList(ARG_RECORDS);
        if (records == null || records.isEmpty()) {
            binding.records.setText(R.string.summary_no_records);
        } else {
            binding.records.setText("🏆 " + String.join("\n🏆 ", records));
        }
        binding.done.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
