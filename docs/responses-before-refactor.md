# API responses before refactoring

What the app sent back for each request in [requests.http](../tracker/requests.http), sent in order to a freshly started app on 2026-12-11. Ids and timestamps change every time.

JSON replies are indented here for reading; the app sends them on one line. Successful report replies are shown exactly as sent.

## 1. Log a run -> 201; first run, so it is the best for both its metrics

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{
  "runName": "rf-depth-8",
  "params": { "model": "random_forest", "maxDepth": "8" },
  "metrics": { "accuracy": 0.91, "f1": 0.88 }
}
```

**Response: 201 Created** (`application/json`)

```json
{
  "run": {
    "id": "0153dd6d-a446-40f9-90f7-b357dff9cbcf",
    "experiment": "churn",
    "runName": "rf-depth-8",
    "params": {
      "model": "random_forest",
      "maxDepth": "8"
    },
    "metrics": {
      "accuracy": 0.91,
      "f1": 0.88
    },
    "createdAt": "2026-12-11T17:46:47.161888100Z"
  },
  "newBestFor": [
    "accuracy",
    "f1"
  ]
}
```

## 2. Log a run with better f1 and worse accuracy -> 201; new best for f1 only

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{
  "runName": "lr-baseline",
  "params": { "model": "logistic_regression" },
  "metrics": { "accuracy": 0.80, "f1": 0.90 }
}
```

**Response: 201 Created** (`application/json`)

```json
{
  "run": {
    "id": "85044e84-7aea-4ae3-9c26-7e8fa59f5481",
    "experiment": "churn",
    "runName": "lr-baseline",
    "params": {
      "model": "logistic_regression"
    },
    "metrics": {
      "accuracy": 0.8,
      "f1": 0.9
    },
    "createdAt": "2026-12-11T17:46:47.184997500Z"
  },
  "newBestFor": [
    "f1"
  ]
}
```

## 3. Best run for rmse before any run has it -> 404 NO_RUN_FOR_METRIC

**Request**

```http
GET /api/experiments/churn/best?metric=rmse
```

**Response: 404 Not Found** (`application/json`)

```json
{
  "code": "NO_RUN_FOR_METRIC",
  "message": "No run in experiment 'churn' has metric 'rmse'"
}
```

## 4. Log a run with rmse -> 201; new best for rmse (first to record it), not for accuracy

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{
  "runName": "gb-200",
  "params": { "model": "gradient_boosting", "trees": "200" },
  "metrics": { "accuracy": 0.85, "rmse": 1.9 }
}
```

**Response: 201 Created** (`application/json`)

```json
{
  "run": {
    "id": "f6d91459-d617-4ad1-ad61-a187d1ad9f38",
    "experiment": "churn",
    "runName": "gb-200",
    "params": {
      "model": "gradient_boosting",
      "trees": "200"
    },
    "metrics": {
      "accuracy": 0.85,
      "rmse": 1.9
    },
    "createdAt": "2026-12-11T17:46:47.195378200Z"
  },
  "newBestFor": [
    "rmse"
  ]
}
```

## 5. List runs, newest first -> 200

**Request**

```http
GET /api/experiments/churn/runs
```

**Response: 200 OK** (`application/json`)

```json
[
  {
    "id": "f6d91459-d617-4ad1-ad61-a187d1ad9f38",
    "experiment": "churn",
    "runName": "gb-200",
    "params": {
      "model": "gradient_boosting",
      "trees": "200"
    },
    "metrics": {
      "accuracy": 0.85,
      "rmse": 1.9
    },
    "createdAt": "2026-12-11T17:46:47.195378200Z"
  },
  {
    "id": "85044e84-7aea-4ae3-9c26-7e8fa59f5481",
    "experiment": "churn",
    "runName": "lr-baseline",
    "params": {
      "model": "logistic_regression"
    },
    "metrics": {
      "accuracy": 0.8,
      "f1": 0.9
    },
    "createdAt": "2026-12-11T17:46:47.184997500Z"
  },
  {
    "id": "0153dd6d-a446-40f9-90f7-b357dff9cbcf",
    "experiment": "churn",
    "runName": "rf-depth-8",
    "params": {
      "model": "random_forest",
      "maxDepth": "8"
    },
    "metrics": {
      "accuracy": 0.91,
      "f1": 0.88
    },
    "createdAt": "2026-12-11T17:46:47.161888100Z"
  }
]
```

## 6. List runs, best f1 first -> 200; gb-200 has no f1, so it comes last

**Request**

```http
GET /api/experiments/churn/runs?sortBy=f1
```

**Response: 200 OK** (`application/json`)

```json
[
  {
    "id": "85044e84-7aea-4ae3-9c26-7e8fa59f5481",
    "experiment": "churn",
    "runName": "lr-baseline",
    "params": {
      "model": "logistic_regression"
    },
    "metrics": {
      "accuracy": 0.8,
      "f1": 0.9
    },
    "createdAt": "2026-12-11T17:46:47.184997500Z"
  },
  {
    "id": "0153dd6d-a446-40f9-90f7-b357dff9cbcf",
    "experiment": "churn",
    "runName": "rf-depth-8",
    "params": {
      "model": "random_forest",
      "maxDepth": "8"
    },
    "metrics": {
      "accuracy": 0.91,
      "f1": 0.88
    },
    "createdAt": "2026-12-11T17:46:47.161888100Z"
  },
  {
    "id": "f6d91459-d617-4ad1-ad61-a187d1ad9f38",
    "experiment": "churn",
    "runName": "gb-200",
    "params": {
      "model": "gradient_boosting",
      "trees": "200"
    },
    "metrics": {
      "accuracy": 0.85,
      "rmse": 1.9
    },
    "createdAt": "2026-12-11T17:46:47.195378200Z"
  }
]
```

## 7. Best run for accuracy -> 200 (higher is better)

**Request**

```http
GET /api/experiments/churn/best?metric=accuracy
```

**Response: 200 OK** (`application/json`)

```json
{
  "id": "0153dd6d-a446-40f9-90f7-b357dff9cbcf",
  "experiment": "churn",
  "runName": "rf-depth-8",
  "params": {
    "model": "random_forest",
    "maxDepth": "8"
  },
  "metrics": {
    "accuracy": 0.91,
    "f1": 0.88
  },
  "createdAt": "2026-12-11T17:46:47.161888100Z"
}
```

## 8. Best run for rmse -> 200 (lower is better)

**Request**

```http
GET /api/experiments/churn/best?metric=rmse
```

**Response: 200 OK** (`application/json`)

```json
{
  "id": "f6d91459-d617-4ad1-ad61-a187d1ad9f38",
  "experiment": "churn",
  "runName": "gb-200",
  "params": {
    "model": "gradient_boosting",
    "trees": "200"
  },
  "metrics": {
    "accuracy": 0.85,
    "rmse": 1.9
  },
  "createdAt": "2026-12-11T17:46:47.195378200Z"
}
```

## 9. Report as CSV -> 200 text/csv

**Request**

```http
GET /api/experiments/churn/report?format=csv
```

**Response: 200 OK** (`text/csv;charset=UTF-8`)

```csv
id,experiment,runName,createdAt,params,metrics
f6d91459-d617-4ad1-ad61-a187d1ad9f38,churn,gb-200,2026-12-11T17:46:47.195378200Z,model=gradient_boosting;trees=200,accuracy=0.85;rmse=1.9
85044e84-7aea-4ae3-9c26-7e8fa59f5481,churn,lr-baseline,2026-12-11T17:46:47.184997500Z,model=logistic_regression,accuracy=0.8;f1=0.9
0153dd6d-a446-40f9-90f7-b357dff9cbcf,churn,rf-depth-8,2026-12-11T17:46:47.161888100Z,model=random_forest;maxDepth=8,accuracy=0.91;f1=0.88
```

## 10. Report as JSON -> 200 application/json

**Request**

```http
GET /api/experiments/churn/report?format=json
```

**Response: 200 OK** (`application/json;charset=UTF-8`)

```json
[
  {"id":"f6d91459-d617-4ad1-ad61-a187d1ad9f38","experiment":"churn","runName":"gb-200","createdAt":"2026-12-11T17:46:47.195378200Z","params":{"model":"gradient_boosting","trees":"200"},"metrics":{"accuracy":0.85,"rmse":1.9}},
  {"id":"85044e84-7aea-4ae3-9c26-7e8fa59f5481","experiment":"churn","runName":"lr-baseline","createdAt":"2026-12-11T17:46:47.184997500Z","params":{"model":"logistic_regression"},"metrics":{"accuracy":0.8,"f1":0.9}},
  {"id":"0153dd6d-a446-40f9-90f7-b357dff9cbcf","experiment":"churn","runName":"rf-depth-8","createdAt":"2026-12-11T17:46:47.161888100Z","params":{"model":"random_forest","maxDepth":"8"},"metrics":{"accuracy":0.91,"f1":0.88}}
]
```

## 11. Report as Markdown -> 200 text/markdown

**Request**

```http
GET /api/experiments/churn/report?format=md
```

**Response: 200 OK** (`text/markdown;charset=UTF-8`)

```markdown
| id | experiment | runName | createdAt | params | metrics |
|---|---|---|---|---|---|
| f6d91459-d617-4ad1-ad61-a187d1ad9f38 | churn | gb-200 | 2026-12-11T17:46:47.195378200Z | model=gradient_boosting;trees=200 | accuracy=0.85;rmse=1.9 |
| 85044e84-7aea-4ae3-9c26-7e8fa59f5481 | churn | lr-baseline | 2026-12-11T17:46:47.184997500Z | model=logistic_regression | accuracy=0.8;f1=0.9 |
| 0153dd6d-a446-40f9-90f7-b357dff9cbcf | churn | rf-depth-8 | 2026-12-11T17:46:47.161888100Z | model=random_forest;maxDepth=8 | accuracy=0.91;f1=0.88 |
```

## 12. Error: no metrics -> 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "empty", "metrics": {} }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "At least one metric is required"
}
```

## 13. Error: unknown metric -> 400 UNKNOWN_METRIC

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "auc-run", "metrics": { "auc": 0.75 } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "UNKNOWN_METRIC",
  "message": "Unknown metric 'auc'"
}
```

## 14. Error: accuracy out of range -> 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "too-good", "metrics": { "accuracy": 1.4 } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Metric 'accuracy' has invalid value 1.4"
}
```

## 15. Error: run name already used in this experiment -> 409 DUPLICATE_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "rf-depth-8", "metrics": { "accuracy": 0.5 } }
```

**Response: 409 Conflict** (`application/json`)

```json
{
  "code": "DUPLICATE_RUN",
  "message": "Run 'rf-depth-8' already exists in experiment 'churn'"
}
```

## 16. Error: experiment with no runs -> 404 EXPERIMENT_NOT_FOUND

**Request**

```http
GET /api/experiments/nope/best?metric=accuracy
```

**Response: 404 Not Found** (`application/json`)

```json
{
  "code": "EXPERIMENT_NOT_FOUND",
  "message": "Experiment 'nope' not found"
}
```

## 17. Error: unsupported report format -> 400 UNSUPPORTED_FORMAT

**Request**

```http
GET /api/experiments/churn/report?format=pdf
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "UNSUPPORTED_FORMAT",
  "message": "Unsupported report format 'pdf'"
}
```

## 18. Edge: best run with no metric parameter -> expect 400 UNKNOWN_METRIC, awkward "null" message

**Request**

```http
GET /api/experiments/churn/best
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "UNKNOWN_METRIC",
  "message": "Unknown metric 'null'"
}
```

## 19. Edge: sort by a metric that does not exist -> expect 400 UNKNOWN_METRIC

**Request**

```http
GET /api/experiments/churn/runs?sortBy=auc
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "UNKNOWN_METRIC",
  "message": "Unknown metric 'auc'"
}
```

## 20. Edge: report with no format parameter -> expect 400 UNSUPPORTED_FORMAT, "null" in message

**Request**

```http
GET /api/experiments/churn/report
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "UNSUPPORTED_FORMAT",
  "message": "Unsupported report format 'null'"
}
```

## 21. Edge: malformed JSON body -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "broken", "metrics": {
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Request body must be JSON with runName, params (text values) and metrics (numbers)"
}
```

## 22. Edge: no body at all -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Request body must be JSON with runName, params (text values) and metrics (numbers)"
}
```

## 23. Edge: metric value is text, not a number -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "text-metric", "metrics": { "accuracy": "high" } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Request body must be JSON with runName, params (text values) and metrics (numbers)"
}
```

## 24. Edge: run name with a space and a symbol -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "runName": "bad name!", "metrics": { "accuracy": 0.5 } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Run name 'bad name!' may only contain letters, digits, '-' and '_'"
}
```

## 25. Edge: run name missing -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: application/json

{ "metrics": { "accuracy": 0.5 } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Run name must not be blank"
}
```

## 26. Edge: experiment name with a space -> expect 400 INVALID_RUN

**Request**

```http
POST /api/experiments/bad%20name/runs
Content-Type: application/json

{ "runName": "ok-name", "metrics": { "accuracy": 0.5 } }
```

**Response: 400 Bad Request** (`application/json`)

```json
{
  "code": "INVALID_RUN",
  "message": "Experiment name 'bad name' may only contain letters, digits, '-' and '_'"
}
```

## 27. Edge: wrong content type -> expect Spring's default 415 body, not {code, message}

**Request**

```http
POST /api/experiments/churn/runs
Content-Type: text/plain

not json
```

**Response: 415 Unsupported Media Type** (`application/json`)

```json
{
  "timestamp": "2026-12-11T17:46:47.298+00:00",
  "status": 415,
  "error": "Unsupported Media Type",
  "path": "/api/experiments/churn/runs"
}
```

## 28. Edge: unknown URL -> expect Spring's default 404 body, not {code, message}

**Request**

```http
GET /api/nothing-here
```

**Response: 404 Not Found** (`application/json`)

```json
{
  "timestamp": "2026-12-11T17:46:47.309+00:00",
  "status": 404,
  "error": "Not Found",
  "path": "/api/nothing-here"
}
```

## 29. Edge: wrong HTTP method -> expect Spring's default 405 body, not {code, message}

**Request**

```http
DELETE /api/experiments/churn/runs
```

**Response: 405 Method Not Allowed** (`application/json`)

```json
{
  "timestamp": "2026-12-11T17:46:47.314+00:00",
  "status": 405,
  "error": "Method Not Allowed",
  "path": "/api/experiments/churn/runs"
}
```

## 30. Edge: params with a comma, quotes, and a pipe, to test report escaping -> 201

**Request**

```http
POST /api/experiments/edge/runs
Content-Type: application/json

{
  "runName": "special-chars",
  "params": { "note": "a,b \"quoted\" | pipe" },
  "metrics": { "accuracy": 0.5 }
}
```

**Response: 201 Created** (`application/json`)

```json
{
  "run": {
    "id": "e746f06b-6bd2-48b8-90a9-692c7b925789",
    "experiment": "edge",
    "runName": "special-chars",
    "params": {
      "note": "a,b \"quoted\" | pipe"
    },
    "metrics": {
      "accuracy": 0.5
    },
    "createdAt": "2026-12-11T17:46:47.317941700Z"
  },
  "newBestFor": [
    "accuracy"
  ]
}
```

## 31. Edge: CSV report with those characters -> expect the cell wrapped in quotes, quotes doubled

**Request**

```http
GET /api/experiments/edge/report?format=csv
```

**Response: 200 OK** (`text/csv;charset=UTF-8`)

```csv
id,experiment,runName,createdAt,params,metrics
e746f06b-6bd2-48b8-90a9-692c7b925789,edge,special-chars,2026-12-11T17:46:47.317941700Z,"note=a,b ""quoted"" | pipe",accuracy=0.5
```

## 32. Edge: Markdown report with those characters -> expect the pipe escaped as \|

**Request**

```http
GET /api/experiments/edge/report?format=md
```

**Response: 200 OK** (`text/markdown;charset=UTF-8`)

```markdown
| id | experiment | runName | createdAt | params | metrics |
|---|---|---|---|---|---|
| e746f06b-6bd2-48b8-90a9-692c7b925789 | edge | special-chars | 2026-12-11T17:46:47.317941700Z | note=a,b "quoted" \| pipe | accuracy=0.5 |
```

## 33. Edge: JSON report with those characters -> expect valid JSON with escaped quotes

**Request**

```http
GET /api/experiments/edge/report?format=json
```

**Response: 200 OK** (`application/json;charset=UTF-8`)

```json
[
  {"id":"e746f06b-6bd2-48b8-90a9-692c7b925789","experiment":"edge","runName":"special-chars","createdAt":"2026-12-11T17:46:47.317941700Z","params":{"note":"a,b \"quoted\" | pipe"},"metrics":{"accuracy":0.5}}
]
```
