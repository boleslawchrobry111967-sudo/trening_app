package pl.trening.feature.training.ui.calendar;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import dagger.hilt.android.AndroidEntryPoint;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import pl.trening.feature.training.R;
import pl.trening.feature.training.databinding.FragmentCalendarBinding;

/** Kalendarz miesiąca: dotknięcie dnia z treningiem otwiera jego szczegóły (T050). */
@AndroidEntryPoint
public final class CalendarFragment extends Fragment {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL yyyy", new Locale("pl", "PL"));
    private static final String[] WEEKDAYS = {"pn", "wt", "śr", "cz", "pt", "sb", "nd"};

    private FragmentCalendarBinding binding;
    private CalendarViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCalendarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(CalendarViewModel.class);
        viewModel.month().observe(getViewLifecycleOwner(), this::render);
        binding.prev.setOnClickListener(v -> viewModel.shift(-1));
        binding.next.setOnClickListener(v -> viewModel.shift(1));
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void render(CalendarViewModel.Month m) {
        binding.title.setText(MONTH.format(m.month()));
        binding.grid.removeAllViews();
        LinearLayout header = row();
        for (String d : WEEKDAYS) {
            TextView t = cell(d);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            header.addView(t);
        }
        binding.grid.addView(header);
        LocalDate day = m.gridStart();
        for (int week = 0; week < 6; week++) {
            LinearLayout r = row();
            for (int i = 0; i < 7; i++) {
                r.addView(dayCell(m, day));
                day = day.plusDays(1);
            }
            binding.grid.addView(r);
        }
    }

    private View dayCell(CalendarViewModel.Month m, LocalDate day) {
        List<CalendarViewModel.DayItem> items = m.items().get(day);
        StringBuilder text = new StringBuilder(String.valueOf(day.getDayOfMonth()));
        if (items != null) {
            for (CalendarViewModel.DayItem item : items) {
                text.append('\n').append(item.done() ? "✓ " : "").append(shortName(item.workoutName()));
            }
        }
        TextView t = cell(text.toString());
        t.setMinHeight(dp(64));
        t.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        t.setPadding(0, dp(4), 0, dp(4));
        boolean inMonth = day.getMonth() == m.month().getMonth();
        t.setAlpha(inMonth ? 1f : 0.4f);
        if (day.equals(m.today())) {
            t.setBackgroundResource(R.drawable.bg_today);
        }
        if (items != null && !items.isEmpty()) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
            String id = items.get(0).scheduledId();
            t.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putString(ScheduledWorkoutFragment.ARG_ID, id);
                NavHostFragment.findNavController(this).navigate(R.id.action_calendar_to_scheduled, args);
            });
        }
        return t;
    }

    /** „A Push” → „A Push”, długie nazwy skrócone do 8 znaków, żeby zmieściły się w komórce. */
    private static String shortName(String name) {
        return name.length() <= 8 ? name : name.substring(0, 7) + "…";
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(requireContext());
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private TextView cell(String text) {
        TextView t = new TextView(requireContext());
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        t.setGravity(Gravity.CENTER);
        t.setText(text);
        t.setTextSize(13);
        return t;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
