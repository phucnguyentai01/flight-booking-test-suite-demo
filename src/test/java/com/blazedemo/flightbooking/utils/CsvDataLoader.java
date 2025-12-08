package com.blazedemo.flightbooking.utils;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight CSV reader for data-driven scenarios.
 */
public final class CsvDataLoader {

  private CsvDataLoader() {
  }

  public static List<Map<String, String>> load(String resourcePath) {
    InputStream resource = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath);
    if (resource == null) {
      throw new IllegalArgumentException("CSV resource not found: " + resourcePath);
    }

    try (CSVReader reader = new CSVReader(new InputStreamReader(resource))) {
      String[] headers = reader.readNext();
      if (headers == null) {
        return List.of();
      }

      List<Map<String, String>> rows = new ArrayList<>();
      String[] row;
      while ((row = reader.readNext()) != null) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < headers.length; i++) {
          String header = headers[i];
          String value = i < row.length ? row[i] : "";
          map.put(header, value);
        }
        rows.add(map);
      }
      return rows;
    } catch (IOException | CsvValidationException e) {
      throw new IllegalStateException("Unable to read CSV: " + resourcePath, e);
    }
  }
}

