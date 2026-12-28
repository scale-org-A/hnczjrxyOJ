package top.hcode.hoj.judge;

import cn.hutool.json.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.FutureTask;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JudgeRunTest {

    private final JudgeRun judgeRun = new JudgeRun();

    @Test
    void submitTaskToThreadPoolReturnsResult() throws Exception {
        FutureTask<JSONObject> futureTask = new FutureTask<>(() -> {
            JSONObject result = new JSONObject();
            result.set("seq", 1);
            return result;
        });

        JSONObject result = judgeRun.submitTaskToThreadPool(futureTask);

        assertEquals(1, result.getInt("seq"));
    }

    @Test
    void submitBatchTaskToThreadPoolPreservesInputOrder() throws Exception {
        FutureTask<JSONObject> slowFirst = new FutureTask<>(() -> buildResult(1, 80));
        FutureTask<JSONObject> fastSecond = new FutureTask<>(() -> buildResult(2, 10));
        FutureTask<JSONObject> fastThird = new FutureTask<>(() -> buildResult(3, 20));

        List<JSONObject> results = judgeRun.submitBatchTaskToThreadPool(
                Arrays.asList(slowFirst, fastSecond, fastThird));

        assertEquals(3, results.size());
        assertEquals(1, results.get(0).getInt("seq"));
        assertEquals(2, results.get(1).getInt("seq"));
        assertEquals(3, results.get(2).getInt("seq"));
    }

    private JSONObject buildResult(int seq, long sleepMillis) throws InterruptedException {
        Thread.sleep(sleepMillis);
        JSONObject result = new JSONObject();
        result.set("seq", seq);
        return result;
    }
}
