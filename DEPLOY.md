# Deployment Guide (No AWS CLI Required)

Everything below is done via the **AWS Console** (browser) at https://console.aws.amazon.com

---

## Step 1: Create OpenSearch Domain (Free Tier)

1. Go to **Amazon OpenSearch Service** → **Create domain**
2. Configure:
   - **Domain name**: `pdf-search`
   - **Deployment type**: `Development and testing`
   - **Version**: `OpenSearch 2.11`
   - **Data nodes**:
     - Instance type: `t3.small.search` *(free-tier: 750 hrs/month for 12 months)*
     - Number of nodes: `1`
   - **Storage**: EBS, `gp3`, `10 GB`
   - **Network**: `Public access`
   - **Access policy**: Choose `Only use fine-grained access control`
   - **Fine-grained access control**: Enable, set master username/password
3. Click **Create** — takes ~15 minutes to become active
4. Once active, copy the **Domain endpoint** (looks like `search-pdf-search-xxxx.us-east-1.es.amazonaws.com`)

## Step 2: Update application.properties

Open `src/main/resources/application.properties` and update:

```properties
spring.elasticsearch.uris=https://search-pdf-search-xxxx.us-east-1.es.amazonaws.com
```

If you enabled fine-grained access control with username/password, also uncomment:
```properties
spring.elasticsearch.username=your-master-username
spring.elasticsearch.password=your-master-password
```

## Step 3: Verify Your AWS Credentials

Your app reads credentials from `~/.aws/credentials` (already exists on your machine).
Make sure it has valid keys:

```
[default]
aws_access_key_id = YOUR_KEY
aws_secret_access_key = YOUR_SECRET
```

Or set them directly in `application.properties`:
```properties
aws.accessKeyId=YOUR_KEY
aws.secretAccessKey=YOUR_SECRET
```

## Step 4: Run Locally

```powershell
$env:JAVA_HOME = "C:\Program Files\Amazon Corretto\jdk21.0.11_10"
.\mvnw.cmd spring-boot:run
```

## Step 5: Test the APIs

| Endpoint | Description | Example |
|---|---|---|
| `GET /ingest?sourcePath=folder/` | Ingest PDFs from S3 prefix | `http://localhost:8080/ingest?sourcePath=documents/` |
| `GET /search?query=keyword` | Search PDF metadata | `http://localhost:8080/search?query=report` |
| `GET /scheduler/status` | Check scheduler status | `http://localhost:8080/scheduler/status` |
| `GET /scheduler/toggle` | Toggle scheduler on/off | `http://localhost:8080/scheduler/toggle` |
| `GET /scheduler/enable?enabled=false` | Disable scheduler | `http://localhost:8080/scheduler/enable?enabled=false` |

---

## ECS Deployment (via AWS Console)

### Step A: Create ECR Repository
1. Go to **Amazon ECR** → **Create repository**
2. Repository name: `pdf-elasticsearch`
3. Click **Create**
4. Click on the repository → **View push commands** — follow the 4 commands to build & push your Docker image
   > You'll need Docker Desktop installed for this step

### Step B: Create ECS Cluster
1. Go to **Amazon ECS** → **Create cluster**
2. Cluster name: `pdf-elasticsearch-cluster`
3. Infrastructure: `AWS Fargate`
4. Click **Create**

### Step C: Create Task Definition
1. Go to **ECS** → **Task definitions** → **Create new task definition**
2. Configure:
   - Family: `pdf-elasticsearch-task`
   - **Launch type**: `AWS Fargate`
   - **OS**: `Linux/X86_64`
   - **CPU**: `0.25 vCPU`
   - **Memory**: `0.5 GB`
   - **Task role**: Create one with S3 read permissions (see Step D)
3. **Container**:
   - Name: `pdf-elasticsearch-app`
   - Image URI: `YOUR_ACCOUNT_ID.dkr.ecr.us-east-1.amazonaws.com/pdf-elasticsearch:latest`
   - Port: `8080`
   - **Environment variables**:
     - `SPRING_ELASTICSEARCH_URIS` = `https://your-opensearch-endpoint`
     - `AWS_S3_BUCKET` = `riyaz-amzn-elastic-search-demo`
     - `AWS_REGION` = `us-east-1`
     - `SCHEDULER_ENABLED` = `true`

### Step D: Create IAM Role for ECS Task (S3 access)
1. Go to **IAM** → **Roles** → **Create role**
2. Trusted entity: `Elastic Container Service Task`
3. Attach policy: `AmazonS3ReadOnlyAccess`
4. Role name: `ecsTaskRole`
5. Also attach `AmazonOpenSearchServiceFullAccess` if using IAM-based auth

### Step E: Run the Service
1. Go to your ECS cluster → **Create service**
2. Launch type: `Fargate`
3. Task definition: `pdf-elasticsearch-task`
4. Desired tasks: `1`
5. Networking: select your default VPC, enable public IP
6. Click **Create service**

### Step F: Get Public IP
1. Go to your cluster → **Tasks** tab → click the running task
2. Find the **Public IP** in the Network section
3. Access: `http://PUBLIC_IP:8080/search?query=test`

---

## Cost Summary (Free Tier)
| Service | Free Tier | Estimated Cost |
|---|---|---|
| OpenSearch `t3.small.search` | 750 hrs/month (12 months) | **$0** |
| S3 | 5 GB storage, 20K GET | **$0** |
| ECR | 500 MB storage | **$0** |
| ECS Fargate (0.25 vCPU + 0.5 GB) | Not free tier | **~$9/month** |
| CloudWatch Logs | 5 GB/month | **$0** |
