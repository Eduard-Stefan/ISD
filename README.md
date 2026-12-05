# ISD - Text Processing

Three word-counting implementations: a multithreaded C++ application, a C++ MapReduce application, and a Java application using Hadoop MapReduce. Each reports total words, unique words, execution time, and word frequencies.

## How the original C++ project works

1. The main thread reads the input file, converts letters to lowercase, and treats non-alphanumeric characters as word separators.
2. Complete words are distributed across worker buffers.
3. Each worker counts its words in a separate frequency map.
4. The main thread waits for the workers, combines their maps, and prints the results in alphabetical order.

Counting is case-insensitive, and numbers are included as words. For example, `Hello, HELLO! 123.` contains three words and two unique words: `hello` appears twice and `123` appears once.

File reading and text preparation happen before the worker threads start. The reported execution time includes reading, preparation, counting, and merging; it excludes printing the results.

## C++ requirements

- Windows.
- Visual Studio with support for `.slnx` solution files and the **Desktop development with C++** workload.
- MSVC platform toolset **v145** and a Windows SDK, as configured in the project.
- C++20 support.

The current implementation uses Microsoft CRT functions (`fopen_s` and `strtok_s`) and is configured for MSVC.

## Build and run

1. Install Git LFS, then clone the repository:

   ```powershell
   git lfs install
   git clone https://github.com/Eduard-Stefan/ISD.git
   cd ISD
   ```

2. Open `TextProcessing/TextProcessing.slnx` in Visual Studio.
3. Select **Release** and **x64** to build the optimized executable used in the command below.
4. Build the solution with **Ctrl+Shift+B**. The build copies the included input files into a `input` folder beside the executable.
5. Run the application with **Ctrl+F5**, or run it from the repository root in PowerShell:

   ```powershell
   .\TextProcessing\x64\Release\TextProcessing.exe
   ```

The application locates its input relative to the executable. Keep the `input` folder beside it if you move the executable.

## Input files

The repository includes five datasets in `input/`:

| File | Nominal size |
| --- | --- |
| `input_10MB.txt` | 10 MB |
| `input_50MB.txt` | 50 MB |
| `input_100MB.txt` | 100 MB |
| `input_200MB.txt` | 200 MB |
| `input_400MB.txt` | 400 MB |

The default input is `input_400MB.txt`. Text is processed byte by byte using C character classification; Unicode-aware word segmentation is not implemented.

## Execution times

The following execution times were supplied from runs of the three projects. The C++ results were recorded in Visual Studio; the Java results use Hadoop MapReduce.

| Input file | TextProcessing (ms) | TextProcessingMapReduce (ms) | TextProcessingHadoop (ms) |
| --- | ---: | ---: | ---: |
| `input_10MB.txt` | 2,022.57 | 2,086.39 | 6,087.71 |
| `input_50MB.txt` | 9,261.16 | 9,316.5 | 6,106.62 |
| `input_100MB.txt` | 17,144.2 | 18,532.7 | 6,120.19 |
| `input_200MB.txt` | 35,563.4 | 36,521.7 | 11,201.84 |
| `input_400MB.txt` | 70,137.8 | 65,854.9 | 21,089.71 |

The application's internal timer includes file reading, text preparation, word counting, and merging, and excludes printing the results.

Use the same build configuration and debugger settings when comparing results. Debug and Release builds can have different execution times, and hardware, system load, and file caching also affect measurements.

## C++ configuration

Change these definitions near the top of `TextProcessing/TextProcessing/TextProcessing.cpp`, then rebuild:

```cpp
#define THREAD_COUNT 4
#define INPUT_FILE "input_400MB.txt"
```

- Set `THREAD_COUNT` to a positive integer to choose the number of worker threads.
- Set `INPUT_FILE` to one of the included filenames to choose the dataset.

These settings are selected at compile time; the application does not accept command-line options for them. To use a custom dataset, add it to the project's resource build items so it is copied during the build, or place it manually in the executable's `input` folder.

For timing comparisons, use the same dataset and build configuration, change the thread count, and repeat each measurement. The reported time covers the whole processing pipeline, including the sequential reading and preparation steps.

## Java / Hadoop project

`TextProcessingHadoop/` is a Maven project targeting Java 17 and depending on Hadoop Client 3.5.0, as declared in `pom.xml`.

1. Install a JDK supporting Java 17 and Maven, or use an IDE with Maven support.
2. Open `TextProcessingHadoop/pom.xml` as a Maven project and load its dependencies.
3. Set the run configuration's working directory to `TextProcessingHadoop/`.
4. Run the `WordCount` main class with the Maven dependencies on the classpath.

To compile with Maven from the repository root:

```powershell
cd TextProcessingHadoop
mvn compile
```

The input is resolved from `../input` relative to the working directory. Change these constants in `src/main/java/WordCount.java` to select the dataset and maximum number of concurrent local map tasks:

```java
static final int THREAD_COUNT = 4;
static final String INPUT_FILE = "input_400MB.txt";
static final String INPUT_FOLDER = "../input";
```

The mapper normalizes text and accumulates word counts locally before emitting them. The reducer sums each word's counts. The application collects the results in a shared in-process map and uses `NullOutputFormat`, so it is intended for local execution. Its timer includes Hadoop job setup and completion as well as result aggregation, and stops before console output.

## Output

Each run prints:

- The number of worker threads used.
- The total word count.
- The unique word count.
- The execution time in milliseconds.
- Every word and its frequency, sorted alphabetically.

## Project structure

- `TextProcessing/`: original word counter and Visual Studio solution.
- `TextProcessingMapReduce/`: MapReduce word counter and Visual Studio solution.
- `TextProcessingHadoop/`: Java/Hadoop word counter, Maven configuration, and logging configuration.
- `input/`: shared datasets copied beside each executable during its build.
