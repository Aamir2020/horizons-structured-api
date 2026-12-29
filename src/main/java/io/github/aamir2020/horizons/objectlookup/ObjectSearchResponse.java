package io.github.aamir2020.horizons.objectlookup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record ObjectSearchResponse(int count, List<Match> matches) {
    public record Match(
            @Schema(description = "Primary SPK ID for use as target.id.", example = "-61") String id,
            String name,
            String classification,
            @Schema(description = "Primary designation, if known.", nullable = true) String designation,
            List<String> aliases) {
    }
}
