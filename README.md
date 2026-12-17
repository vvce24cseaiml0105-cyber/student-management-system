# Engineering Student Result Management System Using CircleCI and Docker

End-to-end pipeline: **GitHub (feature branches + Pull Requests) → CircleCI (Maven build + JUnit tests) → Docker image build → push to Docker Hub → container execution**.

The application is a Java console app that registers an engineering student (name + USN), takes marks for each subject, and generates a result report with grades, total, percentage, SGPA and PASS/FAIL status.

---

## 1. Grading system

| Marks (out of 100) | Grade | Grade points | Performance |
|---|---|---|---|
| 90–100 | O  | 10 | Outstanding |
| 80–89  | A+ | 9  | Excellent |
| 70–79  | A  | 8  | Very Good |
| 60–69  | B+ | 7  | Good |
| 55–59  | B  | 6  | Above Average |
| 50–54  | C  | 5  | Average |
| 40–49  | P  | 4  | Pass |
| 0–39   | F  | 0  | Fail |

> This is a proposed VTU-style grading scale for the project. The college's official grading and its separate internal/external passing rules may differ.

- **Percentage** = total marks ÷ (number of subjects × 100) × 100
- **SGPA** = Σ (grade points × credits) ÷ Σ credits, rounded to 2 decimals
- **Result** = PASS only if every subject has 40 or more marks; otherwise FAIL

## 2. Features

- Student registration with name and USN (USN format checked, e.g. `4VV24CI022`)
- Marks entry for engineering subjects, with credits per subject
- Total marks and percentage
- Automatic grade for each subject
- SGPA weighted by subject credits
- PASS / FAIL status
- Validation: marks outside 0–100, credits outside 1–5, blank names and bad USNs are rejected
- Printable student result report

## 3. Project structure

```
student-management-system/
├── .circleci/
│   └── config.yml                     # CircleCI pipeline
├── src/
│   ├── main/java/com/student/
│   │   ├── Student.java               # name, USN, list of subjects
│   │   ├── Subject.java               # subject name, marks, credits
│   │   ├── GradeCalculator.java       # grades, totals, percentage, SGPA, report
│   │   └── Main.java                  # entry point (sample report / interactive mode)
│   └── test/java/com/student/
│       └── GradeCalculatorTest.java   # JUnit 5 tests
├── pom.xml                            # Maven build
├── Dockerfile                         # multi-stage image (Maven build → JRE runtime)
├── .dockerignore
├── .gitignore
└── README.md
```

## 4. Sample output

```
==========================================
    ENGINEERING STUDENT RESULT SYSTEM
==========================================

Name : Aviksha
USN  : 4VV24CI022

Subject            Marks   Grade   Credits
------------------------------------------
Mathematics           92       O         4
DevOps                85      A+         3
Machine Learning      78       A         4
Computer Networks     68      B+         3
Cloud Computing       82      A+         3
------------------------------------------

Total Marks : 405 / 500
Percentage  : 81.00%
SGPA        : 8.65
Result      : PASS

==========================================
```

SGPA check: (10×4 + 9×3 + 8×4 + 7×3 + 9×3) ÷ (4+3+4+3+3) = 147 ÷ 17 = **8.65**

## 5. Automated tests (JUnit 5)

`GradeCalculatorTest` has 46 test cases, including the ones from the project plan:

| Test case | Input | Expected output |
|---|---|---|
| Outstanding grade | 95 | O |
| Excellent grade | 85 | A+ |
| Pass boundary | 40 | P |
| Fail boundary | 39 | F |
| Invalid marks | 105 | Rejected |
| Negative marks | -5 | Rejected |
| Percentage calculation | 405 / 500 | 81% |
| SGPA calculation | weighted grade points | 8.65 |

It also checks every grade band boundary, pass/fail status, USN and credit validation, the report text, and the interactive input loop.

## 6. Pipeline flow

```
 Developer → feature branch → push → Pull Request
                                   │
                                   ▼
                    CircleCI job: build-and-test   (every branch / PR)
                      • mvn verify  → compile + JUnit tests + jar
                      • test results in the CircleCI Tests tab
                                   │  ✔ PR shows green check
                                   ▼
                    Merge PR into main
                                   │
                                   ▼
                    CircleCI job: build-and-test   (again on main)
                                   │
                                   ▼
                    CircleCI job: build-and-push   (main only)
                      • docker build
                      • smoke test: run container, check SGPA 8.65 and PASS
                      • docker push → Docker Hub (:latest and :<commit-sha>)
```

---

## 7. Step-by-step setup

### Prerequisites
- Accounts: **GitHub**, **CircleCI** (sign up with GitHub), **Docker Hub**
- Installed locally: **Git**, **JDK 17+**, **Maven 3.9+** (Docker Desktop is optional, for local testing)

### Step 1 – Run locally
```bash
mvn verify                                          # build + run all JUnit tests
java -jar target/engineering-result-system.jar      # print the sample report
java -jar target/engineering-result-system.jar --interactive   # enter your own student
```

### Step 2 – Push to GitHub
If the repository already exists, commit the new Java project on a feature branch and open a Pull Request (see Step 7). For a new repository:
```bash
git init
git add .
git commit -m "Engineering Student Result System: Java app, JUnit tests, Dockerfile, CircleCI"
git branch -M main
git remote add origin https://github.com/<your-username>/<repo-name>.git
git push -u origin main
```

### Step 3 – Create a Docker Hub access token
Docker Hub → **Account Settings → Personal access tokens → Generate new token** → permissions **Read & Write** → copy the token (shown only once).

### Step 4 – Connect the repo to CircleCI
Log in at **circleci.com** with GitHub → **Projects → Set Up Project** → choose **"Use the .circleci/config.yml in my repo"** (branch `main`).

### Step 5 – Add Docker Hub secrets to CircleCI
**Project Settings → Environment Variables → Add Environment Variable**

| Name                 | Value                           |
|----------------------|---------------------------------|
| `DOCKERHUB_USERNAME` | your Docker Hub username        |
| `DOCKERHUB_PASSWORD` | the access token from Step 3    |

### Step 6 – Protect `main` (forces the PR workflow)
GitHub repo → **Settings → Branches → Add branch protection rule** (or Rulesets)
- Branch name pattern: `main`
- ✔ Require a pull request before merging
- ✔ Require status checks to pass → select **`ci/circleci: build-and-test`**
  (it appears after the job has run at least once)

### Step 7 – Team workflow: feature branches and Pull Requests
**Adding teammates:** repo → Settings → Collaborators → Add people.
**Working alone?** Create two or three feature branches and open a PR for each.

```bash
git checkout main && git pull
git checkout -b feature/cgpa-calculation
# ... make a change and add a JUnit test for it ...
mvn verify
git add . && git commit -m "Add CGPA calculation"
git push -u origin feature/cgpa-calculation
```
Then on GitHub: **Compare & pull request** → wait for the CircleCI check ✔ → review → **Merge pull request**. After the merge, CircleCI builds and pushes the new image to Docker Hub.

**Demonstrating a failed check:** on a branch, change a grade boundary in `GradeCalculator.java` (for example `marks >= 40` to `marks >= 45`) and push. The JUnit tests fail, the PR shows a red ✘ and GitHub blocks the merge. Revert, push again → green ✔ → merge.

### Step 8 – Run the Docker image
```bash
docker pull <your-username>/student-management-app:latest
docker run --rm <your-username>/student-management-app:latest                    # sample report
docker run --rm -it <your-username>/student-management-app:latest --interactive  # enter a student
```

---

## 8. Screenshots to capture for the report
1. GitHub repo with files and the branch list
2. Pull Requests page (open + merged PRs, with the CircleCI ✔ check)
3. A failed PR check (red ✘) and its fixed version
4. Branch protection rule on `main`
5. CircleCI pipeline view: `build-and-test` → `build-and-push`
6. CircleCI **Tests** tab showing the passed JUnit tests
7. CircleCI environment variables page (values hidden)
8. Docker Hub repository with `latest` and SHA tags
9. Container running locally and printing the result report

## 9. Explaining `.circleci/config.yml`
- **`build-and-test`** uses the `cimg/openjdk:17.0` image, caches Maven dependencies (`~/.m2`), and runs `mvn verify`, which compiles the code, runs the JUnit tests and packages the jar. Surefire XML reports are uploaded so CircleCI shows each test in the Tests tab.
- **`build-and-push`** uses `setup_remote_docker` to get a Docker engine, builds the image with two tags (`latest` and the commit SHA for traceability), runs the container and checks the report shows `SGPA 8.65` and `PASS`, then logs in with the secret token and pushes.
- **`workflows`**: `build-and-push` *requires* `build-and-test` to pass and is *filtered* to the `main` branch, so images are published only from reviewed, merged code.

## 10. Troubleshooting
| Problem | Fix |
|---|---|
| A PR is stuck waiting for `ci/circleci: lint-and-test` | That was the old job name. Update branch protection to require `ci/circleci: build-and-test` |
| `build-and-push` fails at "Check Docker Hub credentials" (or `invalid reference format` on docker build) | `DOCKERHUB_USERNAME` / `DOCKERHUB_PASSWORD` are not set. Add them in CircleCI → Project Settings → Environment Variables, then rerun the workflow |
| `release version 17 not supported` | The job is using a Java 11 image (for example CircleCI's sample config on the `circleci-project-setup` branch). Use this repo's config, which uses `cimg/openjdk:17.0` |
| `denied: requested access to the resource is denied` on push | Check `DOCKERHUB_USERNAME` is exact and the token has Read & Write |
| `build-and-push` never runs | It only runs on `main`; merge the PR first |
| Tests fail in CircleCI | Open the Tests tab to see which case failed, fix it, run `mvn verify` locally, push again |
| Pipeline doesn't trigger | Make sure the project is followed in CircleCI and the config is at `.circleci/config.yml` |
