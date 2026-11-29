package pl.trening.app.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.Comparator;
import java.util.Set;
import javax.inject.Inject;
import pl.trening.app.databinding.FragmentDashboardBinding;
import pl.trening.app.databinding.ItemDashboardTileBinding;
import pl.trening.core.common.feature.FeatureModule;

/** Pulpit z kafelkami modułów (T019). Rdzeń zna tylko interfejs {@link FeatureModule}. */
@AndroidEntryPoint
public final class DashboardFragment extends Fragment {

    @Inject Set<FeatureModule> modules;

    private FragmentDashboardBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        modules.stream().sorted(Comparator.comparing(FeatureModule::id)).forEach(module -> {
            ItemDashboardTileBinding tile = ItemDashboardTileBinding.inflate(getLayoutInflater(), binding.tiles, true);
            tile.getRoot().setOnClickListener(v ->
                    NavHostFragment.findNavController(this).navigate(module.navigationGraphId()));
            module.dashboardTile().observe(getViewLifecycleOwner(), t -> {
                tile.getRoot().setVisibility(t == null ? View.GONE : View.VISIBLE);
                if (t != null) {
                    tile.title.setText(t.title());
                    tile.subtitle.setText(t.subtitle());
                    tile.icon.setImageResource(t.iconRes());
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
