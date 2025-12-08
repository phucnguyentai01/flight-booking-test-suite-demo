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
 * Lightweight CSV reader for data-driven test scenarios.
 * <p>
 * This utility class provides a simple way to load CSV files from the classpath
 * and convert them into a list of maps, where each map represents a row with
 * column headers as keys.
 * </p>
 * <p>
 * Example CSV format:
 * <pre>
 * id,name,email
 * user1,John Doe,john@example.com
 * user2,Jane Smith,jane@example.com
 * </pre>
 * </p>
 * <p>
 * Usage:
 * <pre>
 * List&lt;Map&lt;String, String&gt;&gt; data = CsvDataLoader.load("data/users.csv");
 * String name = data.get(0).get("name"); // "John Doe"
 * </pre>
 * </p>
 */
public final class CsvDataLoader {

  private CsvDataLoader() {
  }

  /**
   * Loads a CSV file from the classpath and returns its contents as a list of maps.
   * <p>
   * The first row of the CSV file is treated as headers and used as keys
   * in the resulting maps. Each subsequent row becomes a map entry.
   * </p>
   *
   * @param resourcePath the classpath-relative path to the CSV file (e.g., "data/users.csv")
   * @return a list of maps, where each map represents a CSV row with headers as keys
   * @throws IllegalArgumentException if the CSV resource is not found
   * @throws IllegalStateException   if the CSV file cannot be read or parsed
   */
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

