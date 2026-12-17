"""Generate database/init.sql with schema and demo seed data.

Run from the repository: python "Source Code/database/generate_init.py"
The generated init.sql is the canonical database initialization script.
"""
from pathlib import Path
import hashlib

ROOT = Path(__file__).resolve().parent.parent
SAMPLES = ROOT / "sample-data"
OUT = ROOT / "database" / "init.sql"


def q(s):
    if s is None:
        return "NULL"
    return "'" + s.replace("\\", "\\\\").replace("'", "''").replace("\n", "\\n") + "'"


def file_meta(name):
    data = (SAMPLES / name).read_bytes()
    return len(data), hashlib.sha256(data).hexdigest()


OS1 = (
    "A process is an independent program in execution. Each process has its own address space, "
    "program counter, stack, and open files. A thread is a unit of execution within a process. "
    "Threads in the same process share the address space, code section, and open files, but each "
    "thread has its own registers, stack, and program counter. Creating a thread is usually cheaper "
    "than creating a process because threads share resources within the same process. Context "
    "switching between threads of the same process is typically faster than switching between "
    "processes."
)
OS2 = (
    "Scheduling: the operating system decides which ready thread or process runs next. Preemptive "
    "scheduling allows the scheduler to interrupt a running task, while non-preemptive scheduling "
    "lets a task run until it blocks or finishes. A race condition occurs when two or more threads "
    "access shared data and at least one writes it without synchronization. Use mutexes, semaphores, "
    "or monitors to protect critical sections. Deadlock requires four conditions: mutual exclusion, "
    "hold and wait, no preemption, and circular wait."
)
OS_TEXT = OS1 + "\n\n" + OS2

DOCX1 = (
    "A set is a well-defined collection of distinct objects. We write x in A when x is an element of A. "
    "The union of A and B, written A union B, contains every element that belongs to A or B. The "
    "intersection of A and B, written A intersect B, contains only elements that belong to both sets. "
    "The complement of A with respect to a universal set U is U minus A."
)
DOCX2 = (
    "De Morgan's laws connect unions, intersections, and complements. The complement of a union is the "
    "intersection of the complements: (A union B)^c = A^c intersect B^c. The complement of an "
    "intersection is the union of the complements: (A intersect B)^c = A^c union B^c. A is a subset of "
    "B when every element of A is also an element of B. Two sets are equal when each is a subset of "
    "the other. A power set is the set of all subsets of a given set and has 2^n elements when the "
    "original set has n elements."
)
DOCX_TABLE = "Operation | Notation\nUnion | A union B\nIntersection | A intersect B"
DOCX_TEXT = DOCX1 + "\n\n" + DOCX2 + "\n\n" + DOCX_TABLE

TXT_TEXT = """Academic Writing Guide

A strong thesis statement tells the reader exactly what your paper argues and why the argument matters. Place the thesis near the end of the introduction so the reader understands the direction of the essay before the body begins. A thesis should be specific and debatable: instead of saying that social media is bad, state which platform, which effect, and which group of users you will examine.

An academic paragraph usually follows a simple pattern. Start with a topic sentence that connects to the thesis, support the claim with evidence from credible sources, explain how the evidence supports the claim, and finish with a sentence that transitions to the next idea. Use direct quotations sparingly and explain them in your own words.

Cite every idea, statistic, or quotation that comes from another source. A citation is needed for both direct quotations and paraphrases. Paraphrasing means restating an idea in your own words and sentence structure while still crediting the original author. Copying text without quotation marks and credit is plagiarism, even if the source appears in the reference list.

Before submitting, revise the argument first, then edit sentence clarity, and finally proofread grammar and punctuation. Read the essay aloud to catch awkward sentences. Check that every in-text citation matches an entry in the references section."""

MD_TEXT = """# Data Structures Cheat Sheet

## Core operations and complexity

| Structure | Access | Search | Insert | Delete |
|---|---|---|---|---|
| Array | O(1) | O(n) | O(n) | O(n) |
| Linked list | O(n) | O(n) | O(1) at known position | O(1) at known position |
| Hash table | - | O(1) average | O(1) average | O(1) average |
| Balanced binary search tree | - | O(log n) | O(log n) | O(log n) |

## Linear structures

An array stores elements in contiguous memory, so indexing is fast but inserting in the middle shifts later elements. A linked list stores nodes connected by references; it grows without resizing but does not support fast random access. A stack is last-in first-out (LIFO): push adds to the top and pop removes from the top. A queue is first-in first-out (FIFO): enqueue adds at the rear and dequeue removes from the front.

## Hashing

A hash table maps keys to buckets using a hash function. With a good hash function and a low load factor, lookup is expected O(1). Collisions can be resolved by separate chaining (each bucket stores a list) or open addressing (probe for another empty slot). A hash table is ideal for frequency counting, membership tests, and caching, but it does not keep keys sorted.

## Trees and graphs

A binary search tree keeps smaller keys on the left and larger keys on the right. If the tree becomes unbalanced, operations degrade to O(n); balanced trees such as AVL or red-black trees keep height O(log n). Breadth-first search explores a graph level by level using a queue, while depth-first search follows one path using recursion or a stack. Dijkstra's algorithm finds shortest paths with non-negative edge weights."""

users = [
    (1, "admin01", "$2a$10$0ENys6.MpwE6XF5hnxIkIOuJmkCUN.boD3lWcEsUUQUjs8At6gg7S", "Site Administrator", "admin@coursehub.edu", "ADMIN", "ACTIVE", "2026-12-01 08:00:00.000000"),
    (2, "instructor01", "$2a$10$P26OmO3z/gaTh5WAHqDQQeuH2CT6ODjXc5aMkHpWIYwTdtf5yDdR6", "Dr. Maya Lin", "maya.lin@coursehub.edu", "INSTRUCTOR", "ACTIVE", "2026-12-01 08:10:00.000000"),
    (3, "instructor02", "$2a$10$0Nqmy6WR7/fShiWpd16qie.4NXY73/csnLDy0sTJelXLzHwdAxniG", "Prof. Daniel Ortiz", "daniel.ortiz@coursehub.edu", "INSTRUCTOR", "ACTIVE", "2026-12-01 08:20:00.000000"),
    (4, "student01", "$2a$10$5r2XuZb8jbKAwsHo3FDepOQQbOSlWYA65gTYBuo60HPSSBjgA93gu", "Alex Chen", "alex.chen@coursehub.edu", "STUDENT", "ACTIVE", "2026-12-01 08:30:00.000000"),
    (5, "student02", "$2a$10$un0s0pLISJhuu2/GcC5YHuXRGlZKbJ94zeGmuUPw3MCvFP.RKKMhS", "Priya Nair", "priya.nair@coursehub.edu", "STUDENT", "ACTIVE", "2026-12-01 08:40:00.000000"),
]
categories = [
    (1, "Computer Science Fundamentals", "CS101", "Core programming, data structures, and operating systems topics.", 1, 1, "2026-12-01 09:00:00.000000"),
    (2, "Discrete Mathematics", "MATH201", "Logic, sets, relations, graphs, and proof techniques.", 1, 1, "2026-12-01 09:05:00.000000"),
    (3, "Academic Writing", "ENG102", "Academic argument, source use, citation, and revision.", 1, 1, "2026-12-01 09:10:00.000000"),
]
pdf_size, pdf_hash = file_meta("Operating_Systems_Week3_Notes.pdf")
docx_size, docx_hash = file_meta("Discrete_Mathematics_Set_Theory.docx")
txt_size, txt_hash = file_meta("Academic_Writing_Guide.txt")
md_size, md_hash = file_meta("Data_Structures_Cheatsheet.md")
docs = [
    (1, 1, 2, "Operating Systems - Week 3 Notes", "Processes, threads, scheduling, race conditions, and deadlock.",
     "Operating_Systems_Week3_Notes.pdf", "os-week3-notes.pdf", "seed/os-week3-notes.pdf", "PDF", pdf_size, pdf_hash, "READY", OS_TEXT, 2, None, "2026-12-10 09:00:00.000000",
     "operating systems,processes,threads,scheduling", 42),
    (2, 2, 3, "Discrete Mathematics - Set Theory", "Sets, set operations, De Morgan's laws, subsets, and power sets.",
     "Discrete_Mathematics_Set_Theory.docx", "discrete-math-set-theory.docx", "seed/discrete-math-set-theory.docx", "DOCX", docx_size, docx_hash, "READY", DOCX_TEXT, 1, None, "2026-12-10 09:15:00.000000",
     "discrete math,sets,logic", 27),
    (3, 3, 3, "Academic Writing Guide", "Thesis statements, paragraph structure, citation, paraphrase, and revision.",
     "Academic_Writing_Guide.txt", "academic-writing-guide.txt", "seed/academic-writing-guide.txt", "TXT", txt_size, txt_hash, "READY", TXT_TEXT, 1, None, "2026-12-10 09:30:00.000000",
     "academic writing,citation,thesis", 18),
    (4, 1, 2, "Data Structures Cheat Sheet", "Arrays, linked lists, stacks, queues, hash tables, trees, and graph traversal.",
     "Data_Structures_Cheatsheet.md", "data-structures-cheatsheet.md", "seed/data-structures-cheatsheet.md", "MD", md_size, md_hash, "READY", MD_TEXT, 1, None, "2026-12-10 09:45:00.000000",
     "data structures,complexity,hashing", 35),
]
chunks = [
    (1, 1, 0, 1, 0, len(OS1), len(OS1), OS1, "2026-12-10 09:00:05.000000"),
    (2, 1, 1, 2, len(OS1) + 2, len(OS1) + 2 + len(OS2), len(OS2), OS2, "2026-12-10 09:00:05.000000"),
    (3, 2, 0, None, 0, len(DOCX_TEXT), len(DOCX_TEXT), DOCX_TEXT, "2026-12-10 09:15:05.000000"),
    (4, 3, 0, None, 0, len(TXT_TEXT), len(TXT_TEXT), TXT_TEXT, "2026-12-10 09:30:05.000000"),
    (5, 4, 0, None, 0, len(MD_TEXT), len(MD_TEXT), MD_TEXT, "2026-12-10 09:45:05.000000"),
]
faqs = [
    (1, 1, 2, "What is the difference between a process and a thread?",
     "A process is an independent program in execution with its own address space, program counter, stack, and open files. A thread is a unit of execution within a process. Threads in the same process share the address space, code section, and open files, but each thread has its own registers, stack, and program counter. Creating a thread is usually cheaper than creating a process, and context switching between threads of the same process is typically faster.",
     5, "ACTIVE", "2026-12-12 10:00:00.000000"),
    (2, 1, 2, "How do I prepare for the operating systems midterm?",
     "Review the Week 3 notes on processes, threads, CPU scheduling, race conditions, and deadlock. Practice explaining the four deadlock conditions and be ready to compare preemptive and non-preemptive scheduling. Also revisit the data structures cheat sheet for complexity comparisons.",
     3, "ACTIVE", "2026-12-12 10:10:00.000000"),
    (3, 2, 3, "What is De Morgan's law for sets?",
     "De Morgan's laws state that the complement of a union is the intersection of the complements, (A union B)^c = A^c intersect B^c, and the complement of an intersection is the union of the complements, (A intersect B)^c = A^c union B^c.",
     2, "ACTIVE", "2026-12-12 10:20:00.000000"),
    (4, 3, 3, "How do I write a strong thesis statement?",
     "A strong thesis statement is specific and debatable. It tells the reader exactly what your paper argues and why the argument matters. Place it near the end of the introduction and make sure the body paragraphs support each part of the claim.",
     1, "ACTIVE", "2026-12-12 10:30:00.000000"),
    (5, None, 1, "Where can I find course materials and FAQs?",
     "Use the Search page to query all uploaded course materials. Matched passages include the source document, category, chunk location, and highlighted keywords. Curated FAQs appear first, and your previous questions are saved under My History.",
     0, "ACTIVE", "2026-12-12 10:40:00.000000"),
    (6, 1, 2, "Are lecture recordings available for the midterm review?",
     "Please contact the instructor for accessibility accommodations.",
     0, "ARCHIVED", "2026-12-12 10:50:00.000000"),
]
query_logs = [
    (1, 4, "difference between process and thread", "HYBRID", None, 3, 86, "2026-12-16 10:15:00.000000"),
    (2, 4, "quantum toaster", "FULLTEXT", None, 0, 32, "2026-12-16 10:20:00.000000"),
    (3, 5, "De Morgan's law for sets", "FAQ", None, 1, 42, "2026-12-16 11:05:00.000000"),
    (4, 5, "hash table collision resolution", "FULLTEXT", None, 1, 55, "2026-12-17 09:30:00.000000"),
]
sources = [
    (1, 1, "FAQ", 1, None, None, "What is the difference between a process and a thread?", "FAQ", faqs[0][4], 1, 1000.0000, "2026-12-16 10:15:00.000000"),
    (2, 1, "CHUNK", None, 1, 1, "Operating Systems - Week 3 Notes", "chunk 1 - p. 1", OS1, 2, 7.4200, "2026-12-16 10:15:00.000000"),
    (3, 1, "CHUNK", None, 1, 2, "Operating Systems - Week 3 Notes", "chunk 2 - p. 2", OS2, 3, 2.1800, "2026-12-16 10:15:00.000000"),
    (4, 3, "FAQ", 3, None, None, "What is De Morgan's law for sets?", "FAQ", faqs[2][4], 1, 1000.0000, "2026-12-16 11:05:00.000000"),
    (5, 4, "CHUNK", None, 4, 5, "Data Structures Cheat Sheet", "chunk 1", MD_TEXT, 1, 5.3100, "2026-12-17 09:30:00.000000"),
]

lines = []
lines.append("-- Intelligent Course Material Q&A and Knowledge Retrieval System")
lines.append("-- MySQL 8.0 initialization script: schema + demo seed data")
lines.append("-- Demo passwords are documented in Source Code/README.md.")
lines.append("")
lines.append("CREATE DATABASE IF NOT EXISTS course_qa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;")
lines.append("USE course_qa;")
lines.append("")
lines.append("SET NAMES utf8mb4;")
lines.append("SET FOREIGN_KEY_CHECKS = 0;")
for table in ["query_log_sources", "query_logs", "document_chunks", "faqs", "documents", "course_categories", "users"]:
    lines.append(f"DROP TABLE IF EXISTS {table};")
lines.append("SET FOREIGN_KEY_CHECKS = 1;")
lines.append("")
lines.append("""CREATE TABLE users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL,
  role VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role (role),
  KEY idx_users_status (status),
  CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'INSTRUCTOR', 'ADMIN')),
  CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE course_categories (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  code VARCHAR(30) NOT NULL,
  description VARCHAR(500) NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_by BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_categories_name (name),
  UNIQUE KEY uk_course_categories_code (code),
  KEY idx_course_categories_active (is_active),
  KEY idx_course_categories_created_by (created_by),
  CONSTRAINT fk_categories_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE documents (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  uploaded_by BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  description VARCHAR(1000) NULL,
  tags VARCHAR(255) NULL,
  original_filename VARCHAR(255) NOT NULL,
  stored_filename VARCHAR(255) NOT NULL,
  file_path VARCHAR(500) NOT NULL,
  file_type VARCHAR(10) NOT NULL,
  file_size BIGINT NOT NULL,
  content_hash VARCHAR(64) NOT NULL,
  status VARCHAR(20) NOT NULL,
  extracted_text LONGTEXT NULL,
  chunk_count INT NOT NULL DEFAULT 0,
  download_count INT NOT NULL DEFAULT 0,
  error_message VARCHAR(1000) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_documents_stored_filename (stored_filename),
  UNIQUE KEY uk_documents_category_hash (category_id, content_hash),
  KEY idx_documents_uploaded_by (uploaded_by),
  KEY idx_documents_category_status (category_id, status),
  KEY idx_documents_status (status),
  KEY idx_documents_created_at (created_at),
  CONSTRAINT fk_documents_category FOREIGN KEY (category_id) REFERENCES course_categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_documents_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT chk_documents_type CHECK (file_type IN ('PDF', 'DOCX', 'TXT', 'MD')),
  CONSTRAINT chk_documents_status CHECK (status IN ('PROCESSING', 'READY', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE document_chunks (
  id BIGINT NOT NULL AUTO_INCREMENT,
  document_id BIGINT NOT NULL,
  chunk_index INT NOT NULL,
  page_number INT NULL,
  start_offset INT NOT NULL,
  end_offset INT NOT NULL,
  char_count INT NOT NULL,
  chunk_text TEXT NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_chunks_document_index (document_id, chunk_index),
  KEY idx_chunks_document (document_id),
  FULLTEXT KEY ft_chunks_text (chunk_text),
  CONSTRAINT fk_chunks_document FOREIGN KEY (document_id) REFERENCES documents (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE faqs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NULL,
  created_by BIGINT NOT NULL,
  question VARCHAR(500) NOT NULL,
  answer TEXT NOT NULL,
  priority INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_faqs_category_status_priority (category_id, status, priority),
  KEY idx_faqs_created_by (created_by),
  KEY idx_faqs_status (status),
  FULLTEXT KEY ft_faqs_question_answer (question, answer),
  CONSTRAINT fk_faqs_category FOREIGN KEY (category_id) REFERENCES course_categories (id) ON DELETE RESTRICT,
  CONSTRAINT fk_faqs_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT chk_faqs_status CHECK (status IN ('ACTIVE', 'ARCHIVED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE query_logs (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  query_text VARCHAR(500) NOT NULL,
  mode VARCHAR(20) NOT NULL,
  answer_text TEXT NULL,
  result_count INT NOT NULL DEFAULT 0,
  latency_ms INT NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_query_logs_user_created (user_id, created_at),
  KEY idx_query_logs_created (created_at),
  KEY idx_query_logs_mode (mode),
  CONSTRAINT fk_query_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT chk_query_logs_mode CHECK (mode IN ('FAQ', 'FULLTEXT', 'HYBRID', 'LLM'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("""CREATE TABLE query_log_sources (
  id BIGINT NOT NULL AUTO_INCREMENT,
  query_log_id BIGINT NOT NULL,
  source_type VARCHAR(10) NOT NULL,
  faq_id BIGINT NULL,
  document_id BIGINT NULL,
  chunk_id BIGINT NULL,
  title_snapshot VARCHAR(255) NOT NULL,
  locator_snapshot VARCHAR(100) NULL,
  snippet_snapshot VARCHAR(1000) NULL,
  rank_no INT NOT NULL,
  score DECIMAL(10,4) NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_query_sources_log_rank (query_log_id, rank_no),
  KEY idx_query_sources_doc (document_id),
  KEY idx_query_sources_chunk (chunk_id),
  KEY idx_query_sources_faq (faq_id),
  CONSTRAINT fk_query_sources_log FOREIGN KEY (query_log_id) REFERENCES query_logs (id) ON DELETE CASCADE,
  CONSTRAINT fk_query_sources_faq FOREIGN KEY (faq_id) REFERENCES faqs (id) ON DELETE SET NULL,
  CONSTRAINT fk_query_sources_document FOREIGN KEY (document_id) REFERENCES documents (id) ON DELETE SET NULL,
  CONSTRAINT fk_query_sources_chunk FOREIGN KEY (chunk_id) REFERENCES document_chunks (id) ON DELETE SET NULL,
  CONSTRAINT chk_query_sources_type CHECK (source_type IN ('FAQ', 'CHUNK'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;""")
lines.append("")
lines.append("-- Demo users (BCrypt password hashes)")
lines.append("INSERT INTO users (id, username, password_hash, full_name, email, role, status, created_at, updated_at) VALUES")
for i, u in enumerate(users):
    end = ";" if i == len(users) - 1 else ","
    lines.append(f"  ({u[0]}, {q(u[1])}, {q(u[2])}, {q(u[3])}, {q(u[4])}, {q(u[5])}, {q(u[6])}, {q(u[7])}, {q(u[7])}){end}")
lines.append("")
lines.append("INSERT INTO course_categories (id, name, code, description, is_active, created_by, created_at, updated_at) VALUES")
for i, c in enumerate(categories):
    end = ";" if i == len(categories) - 1 else ","
    lines.append(f"  ({c[0]}, {q(c[1])}, {q(c[2])}, {q(c[3])}, {c[4]}, {c[5]}, {q(c[6])}, {q(c[6])}){end}")
lines.append("")
lines.append("INSERT INTO documents (id, category_id, uploaded_by, title, description, original_filename, stored_filename, file_path, file_type, file_size, content_hash, status, extracted_text, chunk_count, error_message, created_at, updated_at, tags, download_count) VALUES")
for i, d in enumerate(docs):
    end = ";" if i == len(docs) - 1 else ","
    lines.append(f"  ({d[0]}, {d[1]}, {d[2]}, {q(d[3])}, {q(d[4])}, {q(d[5])}, {q(d[6])}, {q(d[7])}, {q(d[8])}, {d[9]}, {q(d[10])}, {q(d[11])}, {q(d[12])}, {d[13]}, {q(d[14])}, {q(d[15])}, {q(d[15])}, {q(d[16])}, {d[17]}){end}")
lines.append("")
lines.append("INSERT INTO document_chunks (id, document_id, chunk_index, page_number, start_offset, end_offset, char_count, chunk_text, created_at) VALUES")
for i, c in enumerate(chunks):
    end = ";" if i == len(chunks) - 1 else ","
    page = "NULL" if c[3] is None else str(c[3])
    lines.append(f"  ({c[0]}, {c[1]}, {c[2]}, {page}, {c[4]}, {c[5]}, {c[6]}, {q(c[7])}, {q(c[8])}){end}")
lines.append("")
lines.append("INSERT INTO faqs (id, category_id, created_by, question, answer, priority, status, created_at, updated_at) VALUES")
for i, f in enumerate(faqs):
    end = ";" if i == len(faqs) - 1 else ","
    cat = "NULL" if f[1] is None else str(f[1])
    lines.append(f"  ({f[0]}, {cat}, {f[2]}, {q(f[3])}, {q(f[4])}, {f[5]}, {q(f[6])}, {q(f[7])}, {q(f[7])}){end}")
lines.append("")
lines.append("INSERT INTO query_logs (id, user_id, query_text, mode, answer_text, result_count, latency_ms, created_at) VALUES")
for i, item in enumerate(query_logs):
    end = ";" if i == len(query_logs) - 1 else ","
    lines.append(f"  ({item[0]}, {item[1]}, {q(item[2])}, {q(item[3])}, {q(item[4])}, {item[5]}, {item[6]}, {q(item[7])}){end}")
lines.append("")
lines.append("INSERT INTO query_log_sources (id, query_log_id, source_type, faq_id, document_id, chunk_id, title_snapshot, locator_snapshot, snippet_snapshot, rank_no, score, created_at) VALUES")
for i, s in enumerate(sources):
    end = ";" if i == len(sources) - 1 else ","
    faq_id = "NULL" if s[3] is None else str(s[3])
    doc_id = "NULL" if s[4] is None else str(s[4])
    chunk_id = "NULL" if s[5] is None else str(s[5])
    snippet = s[8][:500]
    lines.append(f"  ({s[0]}, {s[1]}, {q(s[2])}, {faq_id}, {doc_id}, {chunk_id}, {q(s[6])}, {q(s[7])}, {q(snippet)}, {s[9]}, {s[10]}, {q(s[11])}){end}")
lines.append("")
lines.append("-- Keep AUTO_INCREMENT values above the explicit seed ids.")
for table in ["users", "course_categories", "documents", "document_chunks", "faqs", "query_logs", "query_log_sources"]:
    lines.append(f"ALTER TABLE {table} AUTO_INCREMENT = 100;")
lines.append("")
lines.append("-- Demo accounts:")
lines.append("-- admin01 / Admin@123")
lines.append("-- instructor01 / Instructor@123")
lines.append("-- instructor02 / Instructor@123")
lines.append("-- student01 / Student@123")
lines.append("-- student02 / Student@123")
lines.append("")

OUT.write_text("\n".join(lines), encoding="utf-8", newline="\n")
print(f"Wrote {OUT} ({OUT.stat().st_size} bytes)")
