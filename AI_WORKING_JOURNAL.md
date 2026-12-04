\# AI Working Journal – Chubb Claims Management



\## 1. Project Overview



\*\*Project:\*\* Chubb Claims Management Platform  

\*\*Backend:\*\* Java, Spring Boot, Spring Data JPA  

\*\*Frontend:\*\* Angular  

\*\*Database:\*\* Oracle  

\*\*Version Control:\*\* Git and GitHub  



The objective is to build a claims management platform that allows claimants to report incidents, track claims, and view policy information while helping claims staff manage claims efficiently.



\## 2. AI Tools Used



AI assistance was used during project development for:



\- Understanding project requirements.

\- Planning backend and frontend implementation.

\- Troubleshooting development issues.

\- Reviewing configuration and security practices.

\- Preparing project documentation.



\## 3. AI-Assisted Decisions



\### Decision 1: Backend Configuration



\*\*Problem:\*\* Database connection details and JWT secret were directly configured in `application.yml`.



\*\*AI suggestion:\*\* Use environment variables instead of hardcoding credentials.



\*\*Decision:\*\* Accepted.



\*\*Reason:\*\* This prevents database credentials and JWT secrets from being exposed in the public GitHub repository.



\*\*Implementation:\*\* Updated the configuration to use `DB\_URL`, `DB\_USERNAME`, `DB\_PASSWORD`, and `JWT\_SECRET`.



\### Decision 2: Git Ignore Configuration



\*\*Problem:\*\* Avoid uploading unnecessary files and local configuration files to GitHub.



\*\*AI suggestion:\*\* Configure `.gitignore` to exclude `node\_modules`, Angular build files, Java `target` files, environment files, and IDE-specific files.



\*\*Decision:\*\* Accepted.



\*\*Reason:\*\* Keeps the repository clean and avoids uploading unnecessary dependencies and generated files.



\### Decision 3: GitHub Repository Setup



\*\*Problem:\*\* The project needed to be uploaded to GitHub for submission.



\*\*AI suggestion:\*\* Initialize Git, stage project files, create a commit, configure the remote repository, and push the code.



\*\*Decision:\*\* Accepted.



\*\*Reason:\*\* Provides version control and makes the source code accessible through GitHub.



\## 4. Git Activities Completed



| Activity | Status |

|---|---|

| Git repository initialized | Completed |

| `.gitignore` configured | Completed |

| Project files staged | Completed |

| Initial commit created | Completed |

| GitHub remote configured | Completed |

| Code pushed to GitHub | Completed |



\*\*Initial commit:\*\* `310da54`



\*\*Commit message:\*\* Initial commit: Chubb Claims Management application



\*\*GitHub Repository:\*\*  

https://github.com/chandra-sekhar-rekadi/chubb-claims-management



\## 5. Challenges and Resolutions



| Challenge | Resolution |

|---|---|

| Git was not initialized | Initialized Git in the project root |

| Database credentials were hardcoded | Changed configuration to environment variables |

| Git showed LF/CRLF warnings | Reviewed them as normal Windows line-ending warnings |

| GitHub remote was not configured | Added the GitHub repository as the origin |

| Project needed to be uploaded | Successfully pushed the master branch |



\## 6. AI Suggestions Reviewed



AI suggestions were reviewed before implementation. Configuration and Git commands were checked against the local project.



Changes involving credentials were accepted to improve security. Git commands were executed step by step and their outputs were verified.



\## 7. Future Improvements



\- Test complete frontend and backend integration.

\- Improve exception handling and validation.

\- Add automated unit and integration tests.

\- Improve logging and monitoring.

\- Review application security.

\- Complete architecture and setup documentation.



\## 8. Personal Reflection



AI assistance helped me understand development issues, improve configuration practices, and complete GitHub setup.



I reviewed the suggested changes and executed the commands myself. I will continue validating the application and understanding the implementation so that I can explain the technical decisions during the project walkthrough.

