package pl.trening.core.common.feature;

import androidx.annotation.DrawableRes;

/** Kafelek modułu na pulpicie, np. „Dzisiejszy trening” / „A Push”. */
public record DashboardTile(String title, String subtitle, @DrawableRes int iconRes) {
}
