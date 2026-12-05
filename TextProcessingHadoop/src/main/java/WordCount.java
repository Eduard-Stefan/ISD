import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.TreeMap;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.NullOutputFormat;

public class WordCount {
    static final int THREAD_COUNT = 4;
    static final String INPUT_FILE = "input_400MB.txt";
    static final String INPUT_FOLDER = "../input";
    private static final Map<String, Long> counts = new TreeMap<>();

    public static class WordMapper extends Mapper<LongWritable, Text, Text, LongWritable> {
        private final Map<String, Long> partialCounts = new HashMap<>();

        @Override
        protected void map(LongWritable key, Text line, Context context) {
            String text = line.toString().replaceAll("[^A-Za-z0-9]+", " ").toLowerCase();
            StringTokenizer words = new StringTokenizer(text);
            while (words.hasMoreTokens()) {
                partialCounts.merge(words.nextToken(), 1L, Long::sum);
            }
        }

        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            for (Map.Entry<String, Long> entry : partialCounts.entrySet()) {
                context.write(new Text(entry.getKey()), new LongWritable(entry.getValue()));
            }
        }
    }

    public static class WordReducer extends Reducer<Text, LongWritable, Text, LongWritable> {
        @Override
        protected void reduce(Text word, Iterable<LongWritable> values, Context context) {
            long sum = 0;
            for (LongWritable value : values) {
                sum += value.get();
            }
            counts.put(word.toString(), sum);
        }
    }

    public static void main(String[] args) throws Exception {
        long start = System.nanoTime();

        Path input = Path.of(INPUT_FOLDER, INPUT_FILE).toAbsolutePath();
        Configuration configuration = new Configuration();
        configuration.setInt("mapreduce.local.map.tasks.maximum", THREAD_COUNT);
        Job job = Job.getInstance(configuration);
        job.setMapperClass(WordMapper.class);
        job.setReducerClass(WordReducer.class);
        job.setOutputFormatClass(NullOutputFormat.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(LongWritable.class);
        FileInputFormat.addInputPath(job, new org.apache.hadoop.fs.Path(input.toUri()));
        FileInputFormat.setMaxInputSplitSize(job, (Files.size(input) + THREAD_COUNT - 1) / THREAD_COUNT);
        job.waitForCompletion(false);

        long totalWords = 0;
        for (long count : counts.values()) {
            totalWords += count;
        }

        double executionTime = (System.nanoTime() - start) / 1_000_000.0;

        System.out.println("Threads used: " + THREAD_COUNT);
        System.out.println("Total words: " + totalWords);
        System.out.println("Unique words: " + counts.size());
        System.out.println("Execution time: " + executionTime + " ms");
        System.out.println();

        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
    }
}
