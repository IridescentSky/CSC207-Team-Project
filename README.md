# Project Name: Note Annotator
## Team Information
Team number : Group 42
### Team Members
- Richard X
- Leyi S
- Gloria L
- Frank H
---
## Project Description
Our project is a Java Swing note annotator in which users can import a project, write annotations in both text or LaTeX, and have an LLM API explain the annotations in the context of the page.

The documents and annotations also persist across sessions.

---
## User Stories

### UI
- **1. Import a PDF:** As a student, I want to be able to import my notes or textbooks and have it displayed on screen, so I can see my resources online and study with them.

- **2. Navigate pages:** As a student, I want to be able to navigate pages to go page-by-page, or skip to a specific page, so that I can read through or find specific pieces of information.

- **3. Dashboard of saved documents:** As a student, I want to have a dashboard of the documents I've imported, so that I can easily access different documents.

- **4. Show/hide annotations:** As a student, I want to be able to show and hide my annotations, so that I read the text underneath as well as the annotations.

### Core Features
- **4. Add a text annotation:** As a student, I want to be able to add raw text annotations, so I can make conceptual notes. 

- **5. Add a LaTeX note:** As a student, I want to be able to add LaTeX annotations, so that I can add mathematical equations in my annotations.

- **6. Explain Notes with LLM** As a student, I want to be able to have an LLM explain my notes in the context of the page, in case I want a refresher after not having seen the content in a while.

### Data Persistence
- **7. Save and reopen:** As a student, I want to be able to have my notes and annotations saved, so that they persist across different sessions when I close the app.

### Quality of Life
- **8. Selectable Text** As a student, I want to be able to select text, so that I can copy-paste relevant information. It would also be more accessible it the text was highlighted as I selected it.

---
## Current Functionality

![Importing a document](/images/import-pdf.png)
Import a document and display it.

![Importing a document](/images/latex-annotation.png)
Add a LaTeX annotation to the document.


---
## User Stories
| Team Member | MVP Use Case |
|-------------|--------------|
| Frank H | Skeleton for annotations, Data Persistence, Annotation Deletion |
| Richard X | Import and view a PDF, page navigation, Selectable text  |
| Gloria L | Highlighting |
| Leyi S | Wireframe, API LLM Integration|

## API Usage
We've used both the Gemini and Groq LLM APIs. In our project, the user can ask an LLM to explain their annotation in the context of the text detected on the page.

This is intended to be helpful when reviewing after not having seen the notes in a while.

---
## Entities
### Document
Document contains the necessary information about the imported PdfDocument, such as the ID, title, and filepath.

### Annotation
Annotation represents a note that the user creates. It contains its own ID, the documentID it belongs to, size and location information, and the raw latex string..

---

## How to Run
