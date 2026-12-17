"""Generate the small sample course files used for seeded demo data and upload tests."""
from pathlib import Path
import hashlib
import shutil

from docx import Document
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet
from reportlab.lib.units import cm
from reportlab.platypus import PageBreak, Paragraph, SimpleDocTemplate, Spacer

ROOT = Path(__file__).resolve().parent
SEED = ROOT.parent / "backend" / "uploads" / "seed"
SEED.mkdir(parents=True, exist_ok=True)

OS_PAGE_1 = (
    "A process is an independent program in execution. Each process has its own address space, "
    "program counter, stack, and open files. A thread is a unit of execution within a process. "
    "Threads in the same process share the address space, code section, and open files, but each "
    "thread has its own registers, stack, and program counter. Creating a thread is usually cheaper "
    "than creating a process because threads share resources within the same process. Context "
    "switching between threads of the same process is typically faster than switching between "
    "processes."
)
OS_PAGE_2 = (
    "Scheduling: the operating system decides which ready thread or process runs next. Preemptive "
    "scheduling allows the scheduler to interrupt a running task, while non-preemptive scheduling "
    "lets a task run until it blocks or finishes. A race condition occurs when two or more threads "
    "access shared data and at least one writes it without synchronization. Use mutexes, semaphores, "
    "or monitors to protect critical sections. Deadlock requires four conditions: mutual exclusion, "
    "hold and wait, no preemption, and circular wait."
)


def make_pdf(path: Path) -> None:
    styles = getSampleStyleSheet()
    doc = SimpleDocTemplate(
        str(path), pagesize=A4,
        leftMargin=2 * cm, rightMargin=2 * cm, topMargin=2 * cm, bottomMargin=2 * cm,
        title="Operating Systems - Week 3 Notes", author="Course Knowledge Hub",
    )
    story = [
        Paragraph("Operating Systems - Week 3 Notes", styles["Title"]),
        Spacer(1, 12),
        Paragraph("Processes and Threads", styles["Heading2"]),
        Paragraph(OS_PAGE_1, styles["BodyText"]),
        PageBreak(),
        Paragraph("Scheduling and Synchronization", styles["Heading2"]),
        Paragraph(OS_PAGE_2, styles["BodyText"]),
    ]
    doc.build(story)


def make_docx(path: Path) -> None:
    doc = Document()
    doc.add_heading("Discrete Mathematics - Set Theory", level=1)
    doc.add_paragraph(
        "A set is a well-defined collection of distinct objects. We write x in A when x is an "
        "element of A. The union of A and B, written A union B, contains every element that belongs "
        "to A or B. The intersection of A and B, written A intersect B, contains only elements that "
        "belong to both sets. The complement of A with respect to a universal set U is U minus A."
    )
    doc.add_paragraph(
        "De Morgan's laws connect unions, intersections, and complements. The complement of a union "
        "is the intersection of the complements: (A union B)^c = A^c intersect B^c. The complement "
        "of an intersection is the union of the complements: (A intersect B)^c = A^c union B^c. "
        "A is a subset of B when every element of A is also an element of B. Two sets are equal when "
        "each is a subset of the other. A power set is the set of all subsets of a given set and has "
        "2^n elements when the original set has n elements."
    )
    table = doc.add_table(rows=3, cols=2)
    table.cell(0, 0).text = "Operation"
    table.cell(0, 1).text = "Notation"
    table.cell(1, 0).text = "Union"
    table.cell(1, 1).text = "A union B"
    table.cell(2, 0).text = "Intersection"
    table.cell(2, 1).text = "A intersect B"
    doc.save(str(path))


TXT_TEXT = """Academic Writing Guide

A strong thesis statement tells the reader exactly what your paper argues and why the argument matters. Place the thesis near the end of the introduction so the reader understands the direction of the essay before the body begins. A thesis should be specific and debatable: instead of saying that social media is bad, state which platform, which effect, and which group of users you will examine.

An academic paragraph usually follows a simple pattern. Start with a topic sentence that connects to the thesis, support the claim with evidence from credible sources, explain how the evidence supports the claim, and finish with a sentence that transitions to the next idea. Use direct quotations sparingly and explain them in your own words.

Cite every idea, statistic, or quotation that comes from another source. A citation is needed for both direct quotations and paraphrases. Paraphrasing means restating an idea in your own words and sentence structure while still crediting the original author. Copying text without quotation marks and credit is plagiarism, even if the source appears in the reference list.

Before submitting, revise the argument first, then edit sentence clarity, and finally proofread grammar and punctuation. Read the essay aloud to catch awkward sentences. Check that every in-text citation matches an entry in the references section.
"""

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

A binary search tree keeps smaller keys on the left and larger keys on the right. If the tree becomes unbalanced, operations degrade to O(n); balanced trees such as AVL or red-black trees keep height O(log n). Breadth-first search explores a graph level by level using a queue, while depth-first search follows one path using recursion or a stack. Dijkstra's algorithm finds shortest paths with non-negative edge weights.
"""

files = {}
pdf = ROOT / "Operating_Systems_Week3_Notes.pdf"
make_pdf(pdf)
files[pdf.name] = "os-week3-notes.pdf"

docx = ROOT / "Discrete_Mathematics_Set_Theory.docx"
make_docx(docx)
files[docx.name] = "discrete-math-set-theory.docx"

txt = ROOT / "Academic_Writing_Guide.txt"
txt.write_text(TXT_TEXT, encoding="utf-8", newline="\n")
files[txt.name] = "academic-writing-guide.txt"

md = ROOT / "Data_Structures_Cheatsheet.md"
md.write_text(MD_TEXT, encoding="utf-8", newline="\n")
files[md.name] = "data-structures-cheatsheet.md"

for src_name, seed_name in files.items():
    src = ROOT / src_name
    shutil.copyfile(src, SEED / seed_name)
    data = src.read_bytes()
    print(f"{src.name}\t{seed_name}\t{len(data)}\t{hashlib.sha256(data).hexdigest()}")
