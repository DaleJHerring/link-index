# AWS Certified Developer – Associate (DVA-C03): 13-week study plan for Dale

This plan prepares you for the AWS Certified Developer – Associate exam, code **DVA-C03**. DVA-C03 has been the live version since Dec 1, 2026; DVA-C02 was retired after Nov 30, 2026, so DVA-C03 is the exam to book. The target is the week of **Mon Mar 15, 2027**, booked by **Sun Feb 14**. The plan assumes 9–11 hours a week: 1 hour each weekday evening and 2–3 hours on each weekend day, about 120–140 hours in total. Weekdays are one short drill plus targeted reading in the AWS docs (no long video courses). Weekends are hands-on labs that add one AWS piece at a time to link-index; each lab is torn down afterward. Weeks 1–11 follow the exam's domain weights, Week 12 is practice exams and weak spots, and Week 13 is light review and logistics. Every core resource is free; paid items are marked optional.

## The exam

| Fact | Verified value | Source |
|---|---|---|
| Exam code and status | **DVA-C03**, live since **Dec 1, 2026**. Registration opened Oct 27, 2026. Last day for DVA-C02 was Nov 30, 2026. | [DVA-C02 vs DVA-C03 comparison][compare]; [AWS T&C blog, Sep 1, 2026][sept-blog] |
| Questions | 65: 50 scored + 15 unscored | [AWS T&C blog][sept-blog]; [exam guide PDF][guide-pdf] |
| Question types | Multiple choice (1 correct of 4 options) and multiple response (2+ correct of 5+ options; you must pick all correct ones to get credit). Unanswered = wrong, and wrong answers carry no extra penalty, so never leave a blank. | [Exam page][exam-page]; [exam guide PDF][guide-pdf] |
| Duration | 130 minutes | [Exam page][exam-page]; [AWS T&C blog][sept-blog] |
| Passing score | 720 on a 100–1,000 scale. Scoring is compensatory: you pass on the overall score, not per domain. | [AWS T&C blog][sept-blog]; [exam guide PDF][guide-pdf] |
| Fee | 150 USD, plus any currency-exchange costs (the exam page links to the exam pricing policy) | [Exam page][exam-page]; [AWS T&C blog][sept-blog] |
| Delivery / validity | Pearson VUE test center or online proctored; valid 3 years | [Exam page][exam-page] |
| Domain 1 | Development with AWS Services: **30%** | [Comparison][compare]; [Domain 1 tasks][d1] |
| Domain 2 | Security: **26%** | [Comparison][compare]; [Domain 2 tasks][d2] |
| Domain 3 | Testing and Deployment: **22%** | [Comparison][compare]; [Domain 3 tasks][d3] |
| Domain 4 | Troubleshooting and Optimization: **22%** | [Comparison][compare]; [Domain 4 tasks][d4] |

**Task statements:**

- **1.1** Develop code for applications hosted on AWS. Now also covers AI-assisted development tools and integrating managed AWS AI services.
- **1.2** Develop code for AWS Lambda.
- **1.3** Use data stores during application development.
- **2.1** Implement authentication and authorization for applications and AWS services.
- **2.2** Implement encryption and manage sensitive data.
- **2.3** Identify and mitigate security risks of using and integrating AI services. This task is new in C03.
- **3.1** Prepare application artifacts to be deployed to AWS.
- **3.2** Implement and automate application testing.
- **3.3** Deploy code with AWS CI/CD services.
- **4.1** Assist in a root cause analysis.
- **4.2** Apply logging, monitoring and observability best practices.
- **4.3** Optimize applications by using AWS services and features.

**What changed from C02.** This matters because many courses and the official sample-question PDF still target C02:

- AI-assisted development (code generation, tests, troubleshooting) appears in every domain.
- Task 2.3 on AI security is new.
- Containers were added: images in ECR, deployment to ECS, EKS and Fargate.
- Presigned URLs now include CloudFront.
- Domain weights moved: D1 went from 32% to 30%, D3 from 24% to 22%, and D4 from 18% to 22%.
- Newly in-scope services include Amazon Bedrock, Bedrock AgentCore, Kiro, Amazon Data Firehose and AWS PrivateLink.

Prompt engineering, RAG design, model selection and SageMaker AI are out of scope.

Note: I could not open the English overview page of the exam guide. The overview figures above come from the Portuguese PDF of the same guide, the exam page and the AWS blog. The task lists come from the English domain pages.

## Weekly plan

**Weekly rhythm:**

- **Mon–Fri, 1 hour:** do the day's drill on paper (5 min), read the linked docs for the week (45 min), then add 10 minutes of notes to a one-page handwritten sheet per domain.
- **Sat, 2–3 hours:** build the lab.
- **Sun, 2–3 hours:** finish the lab, commit the code, tear the lab down, and check the Billing console.

Printing the four domain pages and ticking off skills cuts screen time.

**Domain time in Weeks 1–11:** D1 3 weeks, D2 3, D3 2.5 and D4 2.5. That is about 27/27/23/23%, against weights of 30/26/22/22. D1's small shortfall is made up in the drills, where it gets 20 of 65.

| Week | Dates | Domain focus | Read/learn (free) | Hands-on lab (link-index tie-in) | Checkpoint |
|---|---|---|---|---|---|
| 1 | Mon Dec 14 – Sun Dec 20, 2026 | **D2** Task 2.1: IAM principals and policies, roles, STS, programmatic access. Also account setup. | [Comparison page][compare] and the four domain pages ([D1][d1], [D2][d2], [D3][d3], [D4][d4]); [IAM security best practices][iam-bp]; [SDK for Java 2.x credentials chain][java-creds]; [Control your AWS costs tutorial][budget-tut] | 1. Secure the account: MFA on root, no root access keys, and a separate admin identity for daily use (IAM Identity Center or an IAM user with MFA).<br>2. Create the cost budget (see Cost guardrails).<br>3. Write a `link-index-app` role whose policy allows only `dynamodb:GetItem` and `dynamodb:UpdateItem` on `table/link-index-clicks`, and validate it with IAM Access Analyzer.<br>4. Write a tiny Java `main` that prints `StsClient.getCallerIdentity()`, once with your profile and once after `aws sts assume-role`. | Budget alert email arrives. You can explain identity vs resource policies, trust policies and permissions boundaries without notes. Drills 1–5. |
| 2 | Dec 21 – Dec 27 | **D1** Task 1.3: choosing data stores, DynamoDB keys/indexes/consistency/query vs scan, TTL, caching choice | [DynamoDB partition key design][ddb-pk]; [Atomic counters with an AWS SDK][ddb-counter] (has Java); [ElastiCache caching strategies][cache]; [DynamoDB pricing, free tier section][ddb-price] | 1. Create the `link-index-clicks` table (partition key `linkId`, **provisioned** 5 RCU/5 WCU).<br>2. Add a `ClickCounter` bean using SDK v2 `UpdateItem` with `ADD clicks :one`, called from the existing `POST /api/links/{id}/click`.<br>3. Add per-day items (sort key `day#2027-01-02`) with a TTL attribute 90 days out.<br>4. Query one link's last 7 days. | `./mvnw test` passes with a mocked client, and real counts show in the console. Holiday week: if time is short, skip step 3. |
| 3 | Dec 28 – Jan 3, 2027 | **D1** Task 1.2: Lambda configuration, errors and retries, destinations, API Gateway basics | [API Gateway CRUD tutorial (about 30 min)][apigw-crud]; [Lambda memory][lambda-mem]; [Lambda async retries][lambda-async]; [REST vs HTTP APIs][rest-vs-http] | 1. Do the CRUD tutorial once, then delete it.<br>2. Build an `oembed-lookup` Lambda (Java 21 or Python) behind an HTTP API. `GET /oembed?url=` calls YouTube's oEmbed endpoint and returns the title and thumbnail. Set the timeout, memory and an env var listing allowed hosts. Keep it out of any VPC so it needs no NAT gateway.<br>3. Invoke it asynchronously with an SQS on-failure destination and force one failure. | You can explain sync vs async invocation, the 3 total attempts, and DLQ vs destination. Teardown done. |
| 4 | Jan 4 – Jan 10 | **D1** Task 1.1: decoupling, SQS/SNS/EventBridge, streaming, retries with backoff, serialization, SDK use | [SQS vs SNS vs EventBridge decision guide][msg-guide]; [SQS visibility timeout][sqs-vis]; [Domain 1 Task 1.1 skills][d1] | Moderation notifications:<br>1. When a visitor suggests a link (status `pending`), the API publishes JSON to an SNS topic, `link-index-moderation`.<br>2. Subscribe your email and an SQS queue to the topic.<br>3. An SQS-triggered Lambda writes an audit item with a conditional put (`attribute_not_exists`) keyed on the message ID, so duplicate deliveries are harmless.<br>4. Add a DLQ (`maxReceiveCount` 3) and send a poison message.<br>Optional: an EventBridge Scheduler nightly digest. | The poison message lands in the DLQ, and a duplicate delivery does not double-write. |
| 5 | Jan 11 – Jan 17 | **D2** Task 2.2: encryption at rest and in transit, KMS, secrets, certificates | [KMS cryptography essentials (envelope encryption)][kms-crypto]; [Parameter Store][ssm-ps]; [Secrets Manager pricing][sm-price]; [KMS pricing][kms-price] | 1. Store the owner BCrypt hash as a Parameter Store SecureString, `/link-index/prod/owner-password-hash`. Standard tier with the AWS managed key costs nothing.<br>2. Load it at startup into `linkindex.owner.password-hash`, with an SDK call or Spring Cloud AWS.<br>3. Limit the role to `ssm:GetParameter` on that path.<br>4. With the CLI, `encrypt`/`decrypt` a short string and do one `generate-data-key` envelope round trip. If you create a customer managed key ($1/month, prorated hourly), schedule its deletion the same day. | Owner sign-in works with the hash from SSM, and no secret is in git or in env files. |
| 6 | Jan 18 – Jan 24 | **D2** Task 2.1 (Cognito, federation, presigned URLs) and Task 2.3 (AI security); also D1 1.1.9–1.1.10 (AI tools and services) | [HTTP API JWT authorizers][jwt-auth]; [S3 presigned URLs][presign]; [Bedrock Guardrails filters][guardrails]; [Cognito pricing][cognito-price]; [Domain 2 Task 2.3][d2] | 1. Create a Cognito user pool (Lite/Essentials tiers are free up to 10,000 MAUs) as an alternative owner sign-in, with one user and MFA.<br>2. Protect the Week 3 HTTP API with a JWT authorizer (issuer plus app client ID as audience).<br>3. Add a Lambda that returns a 5-minute presigned PUT URL for uploading a link thumbnail.<br>Optional AI:<br>4. Make a Bedrock Converse call that suggests tags for a link title. Route it through a guardrail with PII masking and the prompt-attack filter, and log metadata only, never the prompt text.<br>5. Use Kiro's free tier to draft unit tests for `VideoUrl`, then review them yourself. | A call without a token gets 401 and a call with a token gets 200. You can name three AI-security controls. |
| 7 | Jan 25 – Jan 31 | **D3** Task 3.1 and skill 3.3.2: artifacts, container images, ECR, config per environment, deploying containers | [ECS Express Mode][ecs-express]; [ECR tag immutability][ecr-immut]; [Elastic Beanstalk Java QuickStart (Corretto 21)][eb-java]; [AppConfig][appconfig]. Note: [App Runner is closed to new customers][apprunner], so skip it. | 1. Write a Dockerfile: Java 21 JRE base, non-root user, health check on `/api/health`.<br>2. Push to ECR, tagged with the git SHA, with tag immutability on and a lifecycle policy that keeps the last 5 images.<br>3. Deploy once, using either ECS Express Mode (Fargate + ALB) or Elastic Beanstalk `eb create --single` (no load balancer, cheaper).<br>4. Inject the owner hash from Parameter Store (`secrets`/`valueFrom` in the task definition). The H2 file is lost on task replacement, which is fine for a demo.<br>5. Tear down the same day. | The public URL returns `/api/health`. After teardown, no ALB, Fargate task or Elastic IP is left. |
| 8 | Feb 1 – Feb 7 | **D3** Tasks 3.2 and 3.3: IaC (SAM, CloudFormation, CDK), test events, versions and aliases, canary, rollback | [SAM gradual deployments][sam-canary]; [Working with the CDK in Java][cdk-java]; [Domain 3 tasks][d3] | 1. Move the click Lambda, the HTTP API and `link-index-clicks` into `infra/template.yaml`.<br>2. Run `sam build`, then `sam local invoke -e events/click.json`, then `sam deploy --guided`.<br>3. Add `AutoPublishAlias: live` and deploy. In a second deploy, add `DeploymentPreference: Canary10Percent5Minutes` with an Errors alarm.<br>4. Ship a bug on purpose and watch CodeDeploy roll back.<br>Optional: build the same table in CDK Java (`cdk init app --language java`, then `cdk diff` and `cdk destroy`). | You have watched a rollback happen, and `sam delete` removes everything. |
| 9 | Feb 8 – Feb 14 | **D3** Task 3.3 (CI/CD) and **D4** Task 4.2 (structured logging, alerts) | [GitHub Actions with IAM roles via OIDC][gha-oidc]; [CodeBuild buildspec reference][buildspec]; [CloudWatch cost guidance][cw-cost] | 1. Add a GitHub Actions workflow to DaleJHerring/link-index that runs `./mvnw verify` on every push.<br>2. On `main`, assume a deploy role through OIDC (trust `sub` = `repo:DaleJHerring/link-index:ref:refs/heads/main`) and run `sam deploy`. No stored keys.<br>3. Write a `buildspec.yml` for the same build to learn the CodeBuild shape. Running it in CodePipeline is optional.<br>4. Make the Lambda log one JSON object per line and set log retention to 7 days.<br>5. Add an EventBridge rule that sends failed deployments to SNS email. | **Book DVA-C03 by Sun Feb 14**, aiming for Mon–Wed, Mar 15–17. The pipeline is green with no stored AWS keys. |
| 10 | Feb 15 – Feb 21 | **D4** Tasks 4.1 and 4.2: root cause analysis, metrics, logs, traces, alarms, health checks | [Logs Insights stats and bin()][cwl-stats]; [Embedded metric format spec][emf]; [X-Ray: OpenTelemetry for Java][otel-java]; [Domain 4 tasks][d4] | 1. Emit a `ClicksRecorded` metric through EMF from the click Lambda.<br>2. Alarm on Lambda `Errors` > 0, notifying SNS.<br>3. Turn on tracing (Lambda active tracing or the ADOT layer) and read the API → Lambda → DynamoDB trace map.<br>4. Break it twice on purpose (a wrong table-name env var, then a missing IAM action). Find each cause from logs and traces only, and write a 5-line incident note. | You have two saved Logs Insights queries and found each fault in under 15 minutes. |
| 11 | Feb 22 – Feb 28 | **D4** Task 4.3: concurrency, memory/compute tuning, messaging tuning, caching, bottlenecks | [CloudFront OAC for S3][cf-oac]; [Lambda SnapStart][snapstart]; [Lambda memory and Power Tuning][lambda-mem]; [ElastiCache strategies][cache] (reread) | 1. Move the front-end (`index.html`, `app.js`, `app.css`) to a private S3 bucket behind CloudFront with OAC. Use a long TTL plus an invalidation after each deploy.<br>2. `app.js` calls relative `/api/...` paths, so design (or build, if the backend is up) a `/api/*` CloudFront behavior pointing to the backend, with no caching.<br>3. Run the click Lambda at three memory sizes and compare GB-seconds.<br>4. Enable SnapStart on a published version and compare init time, then set reserved concurrency.<br>5. Compare ElastiCache and DAX on paper only; both bill hourly. | The site loads from the CloudFront URL. You can justify each TTL and memory setting. |
| 12 | Mar 1 – Mar 7, 2027 | **All domains**: full practice exams, weak spots | Free: the Official Practice Question Set (20 questions) on Skill Builder, described on [Certification prep][cert-prep]; [AWS exam prep plan for DVA-C03][sb-plan]; [DVA-C02 sample questions][c02-samples] (format only, older content). Optional paid: [Skill Builder Individual, $29/month][sb-pricing], which includes the full Official Practice Exam; buy one month and cancel. | No new build. Rebuild your weakest lab from memory with SAM (60–90 min), then `sam delete`. | Practice score recorded per domain. Reread the task statements for your two weakest domains and redo every drill you missed. |
| 13 | Mar 8 – Mar 14 | Light review and logistics | [Certification FAQ][cert-faq] (rescheduling, results, retakes); [Exam page][exam-page] | No labs. Do a final account sweep: delete leftovers and check Bills. | Appointment confirmed and ID ready; run the online-proctoring system check if testing from home. Last change or cancel is 24 hours before the slot, and an exam can be rescheduled only twice. Results come within 5 business days; a retake needs a 14-day wait. |

## Daily drills

There is one drill per weekday, in plan order: drills 1–5 are Week 1, 6–10 are Week 2, and so on, with 56–65 a mixed review for Weeks 12–13. Answer on paper before reading the answer in parentheses. By domain: D1 has 20, D2 17, D3 14 and D4 14.

1. [D2] In the AWS SDK for Java 2.x default chain, which is checked first: environment variables or the `[default]` profile in `~/.aws/credentials`? (Environment variables. Java system properties come even before them.)
2. [D2] Write one policy statement that lets link-index read and increment items only in `link-index-clicks`. (`"Effect":"Allow"`, `"Action":["dynamodb:GetItem","dynamodb:UpdateItem"]`, `"Resource":"arn:aws:dynamodb:<region>:<account>:table/link-index-clicks"`.)
3. [D2] Which STS API returns temporary credentials for a role, and which part of the role decides who may call it? (`AssumeRole`; the role's trust policy.)
4. [D2] A user's identity policy allows `s3:GetObject`, but the permissions boundary on that user does not include it. Can the user read the object? (No. Effective permissions are the overlap of the identity policy and the boundary.)
5. [D2] Which IAM feature drafts a least-privilege policy from a role's actual CloudTrail activity? (IAM Access Analyzer policy generation.)
6. [D1] You need one link's per-day click items, newest first. Query or Scan, and which parameter reverses the order? (Query on the partition key with `ScanIndexForward=false`.)
7. [D1] How many RCUs does one strongly consistent read of a 9 KB item use, and one eventually consistent read? (3, because 9 KB rounds up to three 4 KB units; 1.5.)
8. [D1] Write an UpdateExpression that adds 1 to `clicks` even if the attribute does not exist yet. (`ADD clicks :one`, or `SET clicks = if_not_exists(clicks, :zero) + :one`.)
9. [D1] Daily click items should delete themselves after 90 days without using write capacity. Which feature, and what must the attribute hold? (DynamoDB TTL; a Number holding the expiry time in Unix epoch seconds.)
10. [D1] The "popular links" list is read 1,000 times a minute, changes hourly, and may be up to 5 minutes stale. Which caching pattern and setting fit? (Lazy loading with a 300-second TTL.)
11. [D1] Your Java Lambda is CPU-bound. Which setting gives it more CPU? (Memory. CPU scales with memory, and 1,769 MB is about 1 vCPU.)
12. [D1] An asynchronously invoked function throws an error every time. With default settings, how many attempts does Lambda make in total? (3: the first attempt plus 2 retries.)
13. [D1] You want failed async invocations recorded with error details and sent to SQS. DLQ or on-failure destination? (On-failure destination. It sends an invocation record with the error and request details; a DLQ receives only the discarded event.)
14. [D1] A partner needs API keys and per-client usage plans. HTTP API or REST API? (REST API; usage plans and API keys are REST-only.)
15. [D1] A Lambda must reach a database in private subnets. What do you configure? (VPC subnets and a security group on the function, plus an execution role with ENI permissions such as the `AWSLambdaVPCAccessExecutionRole` managed policy.)
16. [D1] Each moderation message takes up to 50 seconds to process, but the queue uses the default visibility timeout. What goes wrong, and how do you fix it? (The default is 30 s, so the message becomes visible again and is processed twice. Raise the visibility timeout above the processing time, or call `ChangeMessageVisibility`.)
17. [D1] A new-link event must reach an email alert and an audit queue at the same time. Which pattern? (SNS fan-out: one topic with an email subscription and an SQS subscription.)
18. [D1] Messages that fail three times should be set aside for inspection. What do you configure? (A dead-letter queue through a redrive policy with `maxReceiveCount` = 3.)
19. [D1] DynamoDB calls sometimes throw `ProvisionedThroughputExceededException`. What should the client do? (Retry with exponential backoff and jitter. The SDKs already do this, so tune the maximum attempts and don't add a tight retry loop.)
20. [D1] You need per-link ordering of click events and the ability to replay the last 24 hours. SQS standard, SNS or Kinesis Data Streams? (Kinesis Data Streams: ordered per partition key, with records retained for replay.)
21. [D2] Store the owner's BCrypt hash, encrypted with KMS, at no extra charge. Which service and parameter type? (Systems Manager Parameter Store, standard tier, `SecureString`.)
22. [D2] What would you use instead if the value were a database password that must rotate automatically? (AWS Secrets Manager with rotation.)
23. [D2] You must encrypt a 2 MB file under a KMS key. Why not call `Encrypt` directly, and what do you call instead? (`Encrypt` accepts at most 4 KB of plaintext. Call `GenerateDataKey` and encrypt locally with the data key, which is envelope encryption.)
24. [D2] Give SSE-S3, SSE-KMS and client-side encryption one line each. (SSE-S3: S3 owns and manages the keys. SSE-KMS: S3 encrypts with a KMS key you control, and key use is audited in CloudTrail. Client-side: you encrypt before upload, so S3 never sees plaintext.)
25. [D2] You want a free public TLS certificate for a CloudFront distribution on your own domain. Which service, and in which Region? (AWS Certificate Manager, in us-east-1.)
26. [D2] Cognito user pool vs identity pool: which one signs users in and issues JWTs, and which one exchanges a token for temporary AWS credentials? (The user pool issues JWTs; the identity pool provides AWS credentials.)
27. [D2] Your HTTP API JWT authorizer rejects valid Cognito tokens. Which two settings must match the token? (Issuer `https://cognito-idp.<region>.amazonaws.com/<userPoolId>`, and audience = the app client ID.)
28. [D2] A Lambda signs an S3 presigned URL with a 7-day expiry, but the URL stops working within hours. Why? (It was signed with the role's temporary credentials, and a presigned URL can't outlive the credentials that signed it.)
29. [D1] Which managed service would link-index call to have a foundation model suggest tags, and which model-agnostic API would you use? (Amazon Bedrock; the Converse API.)
30. [D2] Visitors' free-text suggestions are sent to a model. Which Bedrock feature masks emails and phone numbers and blocks prompt injection? (Bedrock Guardrails: a sensitive-information filter set to mask, plus the prompt-attack filter.)
31. [D3] CI pushed `link-index:latest` over a working image. Which ECR setting prevents this, and what error does such a push then get? (Tag immutability; `ImageTagAlreadyExistsException`.)
32. [D3] The ECR repository grows by one image per commit. What do you add? (A lifecycle policy, for example one that expires untagged images and keeps the last 5 tagged ones.)
33. [D3] An ECS task reads the owner hash from Parameter Store through the task definition's `secrets`. Which role needs `ssm:GetParameters`: the task execution role or the task role? (The task execution role. The task role is what your application code uses at runtime.)
34. [D3] You want to switch visitor suggestions off in production without a redeploy, and roll back automatically if errors spike. Which service? (An AWS AppConfig feature flag with a deployment strategy and a CloudWatch alarm.)
35. [D3] On the Elastic Beanstalk Java SE platform, which file tells the platform how to start your jar? (`Procfile`, for example `web: java -jar link-index.jar`.)
36. [D3] Which two SAM properties give a function a `live` alias and send 10% of traffic to a new version for 5 minutes before the rest? (`AutoPublishAlias: live` and `DeploymentPreference` with `Type: Canary10Percent5Minutes`.)
37. [D3] How do you test the click Lambda locally with a realistic HTTP API event? (Generate one with `sam local generate-event apigateway http-api-proxy`, save it, then run `sam local invoke -e events/click.json`.)
38. [D3] A CloudFormation stack update fails halfway. What happens by default? (CloudFormation rolls back to the previous working state, ending in `UPDATE_ROLLBACK_COMPLETE`.)
39. [D3] What does a Lambda alias give you that `$LATEST` does not? (A stable ARN that points to a published, immutable version, with optional weighted routing between two versions.)
40. [D3] Which hooks let you run validation Lambdas before and after traffic shifts in a SAM/CodeDeploy deployment? (`PreTraffic` and `PostTraffic`.)
41. [D3] GitHub Actions must deploy to AWS without stored keys. Name the three pieces. (An IAM OIDC provider for `token.actions.githubusercontent.com` with audience `sts.amazonaws.com`; a role whose trust policy limits `sub` to `repo:DaleJHerring/link-index:ref:refs/heads/main`; and `permissions: id-token: write` in the workflow.)
42. [D3] List the buildspec phases in order. (`install`, `pre_build`, `build`, `post_build`.)
43. [D3] Give blue/green, canary and rolling one line each. (Blue/green: a full new environment, then traffic switches, with fast switch-back. Canary: a small share of traffic first, then the rest. Rolling: instances are replaced batch by batch.)
44. [D4] Write one structured log line for a click that makes Logs Insights queries easy. (One JSON object per line, for example `{"level":"INFO","event":"click","linkId":"abc","latencyMs":12}`.)
45. [D4] How do you get an email when a pipeline or deployment fails? (An EventBridge rule matching the failed state-change event, targeting an SNS topic with an email subscription.)
46. [D4] Write a Logs Insights query that counts ERROR lines per 5 minutes. (`filter @message like /ERROR/ | stats count(*) by bin(5m)`)
47. [D4] How do you emit a custom metric `ClicksRecorded` from Lambda without calling `PutMetricData`? (Write an embedded metric format log line whose `_aws.CloudWatchMetrics` block names the namespace, dimensions and metric.)
48. [D4] Why not use `requestId` as a metric dimension? (Each unique value creates a separate custom metric, which is high cardinality and high cost.)
49. [D4] Which tool shows latency per hop for API Gateway → Lambda → DynamoDB, and what do you enable on the function? (AWS X-Ray traces; active tracing, or the ADOT/OpenTelemetry Lambda layer.)
50. [D4] After a deploy, the logs show `AccessDeniedException` for `dynamodb:UpdateItem`. Where is the fix? (In the function's execution role: allow that action on the table ARN.)
51. [D4] Java Lambda cold starts take seconds. Which feature, free for Java, reduces them, and what can't it be combined with? (SnapStart on a published version; it doesn't work with provisioned concurrency.)
52. [D4] At 128 MB a function runs for 2,000 ms; at 1,024 MB it runs for 200 ms. Which costs fewer GB-seconds? (1,024 MB: 1 × 0.2 = 0.2 GB-s, against 0.125 × 2 = 0.25 GB-s.)
53. [D4] The front-end bucket must stay private behind CloudFront. What do you configure? (Origin access control, plus a bucket policy allowing `cloudfront.amazonaws.com` to call `s3:GetObject`, with `AWS:SourceArn` = your distribution's ARN.)
54. [D4] You deployed a new `app.js`, but users still get the old one. Name two fixes. (Create a CloudFront invalidation for `/app.js`, or use versioned file names with long TTLs.)
55. [D4] A read-heavy DynamoDB table needs microsecond reads with no cache code in the app. Which service? (DynamoDB Accelerator, DAX.)
56. [D1] A four-step moderation workflow has to wait for a human approval. Step Functions, or Lambdas calling each other? (Step Functions, using a task-token callback to wait.)
57. [D2] Your CLI scripts must require MFA just as the console does. Which STS call and policy condition key? (`GetSessionToken` with the MFA serial and code; the condition key `aws:MultiFactorAuthPresent`.)
58. [D1] How do you run a Lambda at 02:00 every night without a server? (EventBridge Scheduler, or an EventBridge rule with a cron expression.)
59. [D3] How can the `dev` and `prod` stages of a REST API call different Lambda aliases without duplicating the API? (Use a stage variable for the alias in the Lambda integration ARN, and grant invoke permission for each alias.)
60. [D4] SQS → Lambda: one bad message keeps failing a batch of 10, and the good 9 are reprocessed. What fixes it? (Turn on `ReportBatchItemFailures` on the event source mapping and return only the failed message IDs.)
61. [D2] One user needs time-limited access through the CDN to a single private file. Which CloudFront feature? (A CloudFront signed URL; use signed cookies for many files.)
62. [D1] `linkId` is the partition key, and you now need clicks by `day` across all links. What do you add? (A global secondary index with `day` as its partition key.)
63. [D4] One function's traffic peak throttles the other functions in the account. Which setting both caps that function and guarantees its capacity? (Reserved concurrency.)
64. [D2] A Lambda in a private subnet without a NAT gateway must call Bedrock without going over the internet. What do you add? (An interface VPC endpoint, which is AWS PrivateLink, for the Bedrock runtime.)
65. [D1] Code must upload a 2 GB backup to S3 reliably. Which approach? (Multipart upload, for example the S3 Transfer Manager in the SDK for Java 2.x.)

## Cost guardrails

- **Know which Free Tier you are on.** Customers who are new since July 15, 2025 choose a Free plan or a Paid plan at sign-up:
  - **Credits:** $100 at sign-up, plus up to $100 more, $20 each for trying EC2, RDS, Lambda and Bedrock and for setting up a budget.
  - **How the Free plan ends:** it never bills you, but it blocks some services. It ends after 6 months or when the credits run out. The account is then suspended and erased after 90 days unless you upgrade, and you cannot switch from Paid back to Free.
  - **If you have ever had an AWS account:** you can't get the Free plan or the credits. Older accounts stay on the Legacy Free Tier.
  - **Either way:** always-free allowances still apply. ([Free Tier FAQ][ft-faq], [Free Tier docs][ft-docs], [budget tutorial][budget-tut])
- **Set alerts before the first lab.** Create a monthly cost budget with email alerts in Week 1. On a Paid plan, I suggest a small amount, such as $10, with alerts at 50/80/100%. If your console offers a project spend limit (Paid plan, $20 minimum), set one too. Tag everything `project=link-index` so Cost Explorer can filter it.
- **Stay inside the always-free limits:**
  - **Lambda:** 1M requests and 400,000 GB-seconds a month; provisioned concurrency is not covered ([Lambda pricing][lambda-price]).
  - **DynamoDB:** 25 GB plus 25 RCU and 25 WCU in **provisioned** mode; on-demand is not covered ([DynamoDB pricing][ddb-price]).
  - **Cognito Lite/Essentials:** 10,000 MAUs ([Cognito pricing][cognito-price]).
  - **CloudFront:** 1 TB out and 10M requests ([free networking offers][ft-net]).
  - **Parameter Store standard:** no charge ([Systems Manager pricing][ssm-price]).
  - **KMS:** 20,000 requests a month, and AWS managed keys are free to store ([KMS pricing][kms-price]).
- **Resources billed by the hour: create, test and destroy them the same day.** Prices are us-east-1 examples from the pricing pages:
  - **ALB:** $0.0225/hour plus $0.008 per LCU-hour ([ELB pricing][elb-price]).
  - **Fargate:** about $0.0405 per vCPU-hour plus $0.0044 per GB-hour ([ECS pricing][ecs-price]).
  - **Public IPv4:** $0.005/hour per address, including Beanstalk's Elastic IP ([VPC pricing][vpc-price]).
  - **NAT gateway:** $0.045/hour plus $0.045/GB in the page's Ohio example. Avoid it by keeping Lambdas out of VPCs.
  - **KMS customer managed key:** $1/month.
  - **Secrets Manager:** $0.40 per secret per month ([Secrets Manager pricing][sm-price]).
  - **DAX and ElastiCache:** study these on paper only.

  By my estimate, a Week 7 Express Mode stack left running costs about $1–2 a day. Elastic Beanstalk and ECS Express Mode add no charge of their own; you pay for what they create ([Beanstalk pricing][eb-price], [Express Mode][ecs-express]).
- **Sunday teardown checklist:**
  1. Run `sam delete`, `cdk destroy` and `eb terminate --all`.
  2. Delete the Express Mode service and the ECR images.
  3. Empty and delete the lab S3 buckets.
  4. Set log retention to 7 days or delete the lab log groups, and delete alarms for deleted resources ([CloudWatch cost guidance][cw-cost]).
  5. Open Billing → Bills and confirm each service shows $0.00 or only expected pennies.
- **Paid study tools are optional.**
  - The exam costs $150.
  - Skill Builder Individual is $29/month or $449/year ([Skill Builder][sb-pricing]). Take one month in Week 12 for the Official Practice Exam, then cancel.
  - Kiro's free plan (50 credits/month) is enough; Pro costs $20/month ([Kiro pricing][kiro-price]).
  - Do not use exam dumps. They break the AWS certification agreement and don't teach anything.

## Sources

Exam and certification:
- [AWS Certified Developer – Associate exam page](https://aws.amazon.com/certification/certified-developer-associate/)
- [AWS Training and Certification blog: certification updates, September 2026](https://aws.amazon.com/blogs/training-and-certification/september-2026-new-offerings/)
- [Comparison of DVA-C02 and DVA-C03](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/dva-03-comparison.html)
- [DVA-C03 Content Domain 1](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain1.html), [Domain 2](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain2.html), [Domain 3](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain3.html), [Domain 4](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain4.html)
- [DVA-C03 exam guide PDF (Portuguese edition)](https://docs.aws.amazon.com/pt_br/aws-certification/latest/developer-associate-03/developer-associate-03.pdf)
- [AWS Certification exam guides index (lists DVA-C03 only)](https://docs.aws.amazon.com/aws-certification/latest/examguides/aws-certification-exam-guides.html)
- [DVA-C02 sample questions PDF](https://d1.awsstatic.com/training-and-certification/docs-dev-associate/AWS-Certified-Developer-Associate_Sample-Questions.pdf)
- [Prepare for your AWS Certification exam](https://aws.amazon.com/certification/certification-prep/)
- [AWS Skill Builder: free and subscription content](https://aws.amazon.com/training/digital/)
- [AWS Certification FAQs](https://aws.amazon.com/certification/faqs/)

Free Tier and pricing:
- [AWS Free Tier FAQs](https://aws.amazon.com/free/faqs/)
- [Explore AWS services with AWS Free Tier (Billing docs)](https://docs.aws.amazon.com/en_us/awsaccountbilling/latest/aboutv2/free-tier.html)
- [What's New, July 2025: $200 credits and 6-month free plan](https://aws.amazon.com/about-aws/whats-new/2025/07/aws-free-tier-credits-month-free-plan)
- [AWS Free Tier](https://aws.amazon.com/free)
- [Free networking offers (CloudFront)](https://aws.amazon.com/free/networking/)
- [Control your AWS costs (budget tutorial)](https://docs.aws.amazon.com/hands-on/latest/control-your-costs-free-tier-budgets/control-your-costs-free-tier-budgets.html)
- [Lambda pricing](https://aws.amazon.com/lambda/pricing/), [DynamoDB pricing](https://aws.amazon.com/dynamodb/pricing/), [KMS pricing](https://aws.amazon.com/kms/pricing/), [Secrets Manager pricing](https://aws.amazon.com/secrets-manager/pricing/), [Systems Manager pricing](https://aws.amazon.com/systems-manager/pricing/)
- [ECS/Fargate pricing](https://aws.amazon.com/ecs/pricing/), [Elastic Load Balancing pricing](https://aws.amazon.com/elasticloadbalancing/pricing/), [VPC pricing](https://aws.amazon.com/vpc/pricing/), [Cognito pricing](https://aws.amazon.com/cognito/pricing/), [Elastic Beanstalk pricing](https://aws.amazon.com/elasticbeanstalk/pricing/)
- [Kiro pricing](https://kiro.dev/pricing/)

Service docs used for the labs and drills:
- [AWS App Runner availability change](https://docs.aws.amazon.com/apprunner/latest/dg/apprunner-availability-change.html)
- [Amazon ECS Express Mode](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/express-service-overview.html)
- [IAM security best practices](https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html)
- [SDK for Java 2.x default credentials provider chain](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html)
- [DynamoDB partition key design](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-partition-key-design.html)
- [DynamoDB atomic counters with an AWS SDK](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/example_dynamodb_Scenario_AtomicCounterOperations_section.html)
- [ElastiCache caching strategies](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/Strategies.html)
- [Tutorial: CRUD HTTP API with Lambda and DynamoDB](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-dynamo-db.html)
- [Configure Lambda memory](https://docs.aws.amazon.com/lambda/latest/dg/configuration-memory.html)
- [Lambda async error handling and retries](https://docs.aws.amazon.com/lambda/latest/dg/invocation-async-error-handling.html)
- [Choose between REST APIs and HTTP APIs](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-vs-rest.html)
- [SQS, SNS or EventBridge? (decision guide)](https://docs.aws.amazon.com/decision-guides/latest/decision-guides/sns-or-sqs-or-eventbridge.html)
- [SQS visibility timeout](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-visibility-timeout.html)
- [AWS KMS cryptography essentials](https://docs.aws.amazon.com/kms/latest/developerguide/kms-cryptography.html)
- [Systems Manager Parameter Store](https://docs.aws.amazon.com/systems-manager/latest/userguide/systems-manager-parameter-store.html)
- [HTTP API JWT authorizers](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html)
- [S3 presigned URLs](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)
- [Bedrock Guardrails: create your guardrail](https://docs.aws.amazon.com/bedrock/latest/userguide/guardrails-components.html)
- [ECR image tag mutability](https://docs.aws.amazon.com/AmazonECR/latest/userguide/image-tag-mutability.html)
- [Elastic Beanstalk Java QuickStart](https://docs.aws.amazon.com/elasticbeanstalk/latest/dg/java-quickstart.html)
- [What is AWS AppConfig?](https://docs.aws.amazon.com/appconfig/latest/userguide/what-is-appconfig.html)
- [SAM gradual deployments](https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/automating-updates-to-serverless-apps.html)
- [Working with the AWS CDK in Java](https://docs.aws.amazon.com/cdk/v2/guide/work-with-cdk-java.html)
- [Use IAM roles to connect GitHub Actions to AWS](https://aws.amazon.com/blogs/security/use-iam-roles-to-connect-github-actions-to-actions-in-aws/)
- [CodeBuild buildspec reference](https://docs.aws.amazon.com/codebuild/latest/userguide/build-spec-ref.html)
- [Analyzing and reducing CloudWatch costs](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/cloudwatch_billing.html)
- [CloudWatch Logs Insights `stats`](https://docs.aws.amazon.com/AmazonCloudWatch/latest/logs/CWL_QuerySyntax-Stats.html)
- [Embedded metric format specification](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/CloudWatch_Embedded_Metric_Format_Specification.html)
- [X-Ray: migrating to OpenTelemetry Java](https://docs.aws.amazon.com/xray/latest/devguide/xray-migration-opentelemetry.html)
- [CloudFront: restrict access to an S3 origin (OAC)](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html)
- [Lambda SnapStart](https://docs.aws.amazon.com/lambda/latest/dg/snapstart.html)

Linked but not opened (my fetches were blocked): the [English DVA-C03 exam guide overview](https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03.html) and the [Skill Builder DVA-C03 exam prep plan](https://skillbuilder.aws/category/exam-prep/developer-associate-DVA-C03), both linked from the exam page.

[exam-page]: https://aws.amazon.com/certification/certified-developer-associate/
[sept-blog]: https://aws.amazon.com/blogs/training-and-certification/september-2026-new-offerings/
[compare]: https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/dva-03-comparison.html
[d1]: https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain1.html
[d2]: https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain2.html
[d3]: https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain3.html
[d4]: https://docs.aws.amazon.com/aws-certification/latest/developer-associate-03/developer-associate-03-domain4.html
[guide-pdf]: https://docs.aws.amazon.com/pt_br/aws-certification/latest/developer-associate-03/developer-associate-03.pdf
[c02-samples]: https://d1.awsstatic.com/training-and-certification/docs-dev-associate/AWS-Certified-Developer-Associate_Sample-Questions.pdf
[cert-prep]: https://aws.amazon.com/certification/certification-prep/
[sb-pricing]: https://aws.amazon.com/training/digital/
[sb-plan]: https://skillbuilder.aws/category/exam-prep/developer-associate-DVA-C03
[cert-faq]: https://aws.amazon.com/certification/faqs/
[ft-faq]: https://aws.amazon.com/free/faqs/
[ft-docs]: https://docs.aws.amazon.com/en_us/awsaccountbilling/latest/aboutv2/free-tier.html
[ft-net]: https://aws.amazon.com/free/networking/
[budget-tut]: https://docs.aws.amazon.com/hands-on/latest/control-your-costs-free-tier-budgets/control-your-costs-free-tier-budgets.html
[lambda-price]: https://aws.amazon.com/lambda/pricing/
[ddb-price]: https://aws.amazon.com/dynamodb/pricing/
[kms-price]: https://aws.amazon.com/kms/pricing/
[sm-price]: https://aws.amazon.com/secrets-manager/pricing/
[ssm-price]: https://aws.amazon.com/systems-manager/pricing/
[ecs-price]: https://aws.amazon.com/ecs/pricing/
[elb-price]: https://aws.amazon.com/elasticloadbalancing/pricing/
[vpc-price]: https://aws.amazon.com/vpc/pricing/
[cognito-price]: https://aws.amazon.com/cognito/pricing/
[eb-price]: https://aws.amazon.com/elasticbeanstalk/pricing/
[kiro-price]: https://kiro.dev/pricing/
[apprunner]: https://docs.aws.amazon.com/apprunner/latest/dg/apprunner-availability-change.html
[ecs-express]: https://docs.aws.amazon.com/AmazonECS/latest/developerguide/express-service-overview.html
[iam-bp]: https://docs.aws.amazon.com/IAM/latest/UserGuide/best-practices.html
[java-creds]: https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html
[ddb-pk]: https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-partition-key-design.html
[ddb-counter]: https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/example_dynamodb_Scenario_AtomicCounterOperations_section.html
[cache]: https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/Strategies.html
[apigw-crud]: https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-dynamo-db.html
[lambda-mem]: https://docs.aws.amazon.com/lambda/latest/dg/configuration-memory.html
[lambda-async]: https://docs.aws.amazon.com/lambda/latest/dg/invocation-async-error-handling.html
[rest-vs-http]: https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-vs-rest.html
[msg-guide]: https://docs.aws.amazon.com/decision-guides/latest/decision-guides/sns-or-sqs-or-eventbridge.html
[sqs-vis]: https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-visibility-timeout.html
[kms-crypto]: https://docs.aws.amazon.com/kms/latest/developerguide/kms-cryptography.html
[ssm-ps]: https://docs.aws.amazon.com/systems-manager/latest/userguide/systems-manager-parameter-store.html
[jwt-auth]: https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-jwt-authorizer.html
[presign]: https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html
[guardrails]: https://docs.aws.amazon.com/bedrock/latest/userguide/guardrails-components.html
[ecr-immut]: https://docs.aws.amazon.com/AmazonECR/latest/userguide/image-tag-mutability.html
[eb-java]: https://docs.aws.amazon.com/elasticbeanstalk/latest/dg/java-quickstart.html
[appconfig]: https://docs.aws.amazon.com/appconfig/latest/userguide/what-is-appconfig.html
[sam-canary]: https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/automating-updates-to-serverless-apps.html
[cdk-java]: https://docs.aws.amazon.com/cdk/v2/guide/work-with-cdk-java.html
[gha-oidc]: https://aws.amazon.com/blogs/security/use-iam-roles-to-connect-github-actions-to-actions-in-aws/
[buildspec]: https://docs.aws.amazon.com/codebuild/latest/userguide/build-spec-ref.html
[cw-cost]: https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/cloudwatch_billing.html
[cwl-stats]: https://docs.aws.amazon.com/AmazonCloudWatch/latest/logs/CWL_QuerySyntax-Stats.html
[emf]: https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/CloudWatch_Embedded_Metric_Format_Specification.html
[otel-java]: https://docs.aws.amazon.com/xray/latest/devguide/xray-migration-opentelemetry.html
[cf-oac]: https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html
[snapstart]: https://docs.aws.amazon.com/lambda/latest/dg/snapstart.html
