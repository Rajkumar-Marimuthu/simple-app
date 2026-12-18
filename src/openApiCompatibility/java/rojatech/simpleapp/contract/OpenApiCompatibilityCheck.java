package rojatech.simpleapp.contract;

import java.io.File;

import org.openapitools.openapidiff.core.OpenApiCompare;
import org.openapitools.openapidiff.core.model.ChangedOpenApi;

public class OpenApiCompatibilityCheck {

  public static void main(String[] args) throws Exception {
    File baseline = new File(args[0]);
    File current = new File(args[1]);
    ChangedOpenApi diff = OpenApiCompare.fromFiles(baseline, current);

    if (diff.isChanged().isIncompatible()) {
      throw new IllegalStateException(
          "The current OpenAPI contract breaks the v1 baseline:\n" + diff);
    }
  }
}
