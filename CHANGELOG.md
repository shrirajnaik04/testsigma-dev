# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

## [Unreleased] - December 2025

### Fixed

#### Multiple Browser Windows Opening During Test Execution

Fixed a critical race condition where multiple browser windows were opening when executing a single test case in Hybrid execution mode.

**Root Cause:**
A race condition occurred between agent polling and status updates:

1. Local agent polls server every 3 seconds for pending executions
2. Server's `findQueuedHybridEnvironment()` included `IN_PROGRESS` status in the query
3. Agent starts execution (creates browser window)
4. Before status is updated, agent polls again within 3 seconds
5. Same execution is returned (status still in query range)
6. Agent starts another execution → multiple browser windows

**Changes Made:**

**Server Side:**

- `TestDeviceResultService.java`: Removed `STATUS_IN_PROGRESS` from `findQueuedHybridEnvironment()` query to prevent duplicate pickup
- `AgentsController.java`: Added immediate status update to `IN_PROGRESS` when dispatching execution to agent, before returning the execution data

**Local Agent Side:**

- `LocalRunScheduler.java`: Added `ConcurrentHashMap`-backed Set to track currently executing environment result IDs
- `LocalRunScheduler.java`: Check if environment is already executing before starting new execution task
- `LocalTestPlanRunTask.java`: Added `onCompleteCallback` field to notify scheduler when execution completes
- `LocalTestPlanRunTask.java`: Callback removes environment ID from tracking set after execution finishes

**Files Modified:**

- `server/src/main/java/com/testsigma/service/TestDeviceResultService.java`
- `server/src/main/java/com/testsigma/controller/api/agent/AgentsController.java`
- `local-agent/src/main/java/com/testsigma/agent/schedulers/LocalRunScheduler.java`
- `local-agent/src/main/java/com/testsigma/agent/tasks/LocalTestPlanRunTask.java`

#### Chrome Recorder - Steps Not Saving After Recording

Fixed an issue where recorded steps were not appearing in the test case after stopping the Chrome Recorder.

**Root Cause:**
When the recorder was stopped, the UI called `stopSpying()` but did not refresh the step list from the server.

**Changes Made:**

- `ui/src/app/components/webcomponents/test-step-form.component.ts`: Updated `stopSpying()` method to call `fetchSteps(true)` after stopping the recorder, ensuring the step list refreshes with newly recorded steps.

**Files Modified:**

- `ui/src/app/components/webcomponents/test-step-form.component.ts`

#### Hybrid Execution Mode - Test Execution Not Starting

Fixed a critical issue where test executions were not starting when using "Local Devices" (Hybrid execution mode). The browser window would not open and tests remained in "Queued" status indefinitely.

**Root Cause:**
The server was querying for test results with `NOT_EXECUTED` status instead of `QUEUED` status when fetching pending test cases for Hybrid execution.

**Changes Made:**

**Server Side:**

- `AgentExecutionService.java`: Updated `fetchNextPendingTestCases()` to use `findPendingTestSuiteResultsByResult()` method with `ResultConstant.QUEUED`
- `TestSuiteResultRepository.java`: Added `findPendingTestSuiteResultsByResult()` method to query by result status
- `TestDeviceResultRepository.java`: Added `findPendingTestDeviceResultsByResult()` method
- `TestSuiteResultService.java`: Added service method to fetch pending results by status
- `TestDeviceResultService.java`: Added service method to fetch pending results by status

**Local Agent Side:**

- `LocalTestPlanRunTask.java`: Changed from constructor injection to field injection (`@Autowired`) for Spring-managed beans. This is required because the class is a prototype-scoped bean created via `applicationContext.getBean(Class, args)`, which only passes the specified constructor arguments.

**Files Modified:**

- `server/src/main/java/com/testsigma/service/AgentExecutionService.java`
- `server/src/main/java/com/testsigma/repository/TestSuiteResultRepository.java`
- `server/src/main/java/com/testsigma/repository/TestDeviceResultRepository.java`
- `server/src/main/java/com/testsigma/service/TestSuiteResultService.java`
- `server/src/main/java/com/testsigma/service/TestDeviceResultService.java`
- `local-agent/src/main/java/com/testsigma/agent/tasks/LocalTestPlanRunTask.java`

### Technical Notes

#### Spring Bean Injection in Prototype-Scoped Beans

When using `applicationContext.getBean(Class, args)` to create prototype-scoped beans, Spring only passes the provided constructor arguments. Any Spring-managed dependencies must use field injection (`@Autowired`) rather than constructor injection.

**Incorrect (causes BeanCreationException):**

```java
public class MyPrototypeBean {
    private final MyService service;  // Spring bean
    private final MyEntity entity;    // Passed via getBean()

    public MyPrototypeBean(MyService service, MyEntity entity) {
        // Spring can't inject 'service' when getBean(Class, entity) is called
    }
}
```

**Correct:**

```java
public class MyPrototypeBean {
    @Autowired
    private MyService service;  // Field injection for Spring beans

    private final MyEntity entity;

    public MyPrototypeBean(MyEntity entity) {
        this.entity = entity;  // Only non-Spring dependencies in constructor
    }
}
```

## [Previous Versions]

See GitHub release history for changes prior to December 2025.
