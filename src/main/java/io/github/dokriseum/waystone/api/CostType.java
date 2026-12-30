package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.Optional;

/** Liest eine Art von Kosten aus einem Abschnitt {@code cost} der config.yml. */
@FunctionalInterface
public interface CostType {

    /** @return leer, wenn diese Art von Kosten dort nicht eingestellt ist */
    Optional<CostPart> read(ConfigReader costSection);
}
