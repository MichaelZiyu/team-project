"""Build a draw.io diagram from simple line commands.

Commands (one per line, case-insensitive keyword):
    new ClassName            create a box labelled ClassName
    connect Class1 Class2    draw a straight line between two boxes
    END                      stop reading and write the .drawio file

Usage:
    python txt2drawio.py [output.drawio]
    python txt2drawio.py out.drawio < commands.txt
"""

import math
import sys
from xml.sax.saxutils import quoteattr

BOX_HEIGHT = 60
MIN_BOX_WIDTH = 120
CHAR_WIDTH = 9      # rough pixel width of one character at the default font size
GAP = 100           # empty space between neighbouring boxes


def read_commands():
    """Read commands until END (or end of input); return class names and edges."""
    classes = []
    edges = []
    interactive = sys.stdin.isatty()
    with open("commands.txt", encoding = 'utf-8') as f:
        while True:
            try:
                line = f.readline().strip()
            except EOFError:
                break
            if not line:
                continue
            parts = line.split()
            cmd = parts[0].lower()

            if cmd == "end":
                break
            if cmd == "new" and len(parts) == 2:
                name = parts[1]
                if name in classes:
                    print(f"  [warn] {name} already exists, ignored")
                else:
                    classes.append(name)
            elif cmd == "connet" and len(parts) == 3:
                a, b = parts[1], parts[2]
                for name in (a, b):
                    if name not in classes:
                        classes.append(name)
                        print(f"  [warn] {name} did not exist, created automatically")
                edges.append((a, b))
            else:
                print("  [error] usage: new ClassName | connect Class1 Class2 | END")
    return classes, edges


def grid_layout(count, box_width):
    """Place boxes on a near-square grid with equal spacing in both directions.

    The incomplete last row is centred so the whole picture stays symmetric.
    """
    if count == 0:
        return []
    cols = math.ceil(math.sqrt(count))
    step = box_width + GAP          # same centre-to-centre distance horizontally and vertically
    positions = []
    for i in range(count):
        row, col = divmod(i, cols)
        in_this_row = min(cols, count - row * cols)
        offset = (cols - in_this_row) * step / 2
        x = offset + col * step
        y = row * step
        positions.append((x, y))
    return positions


def build_xml(classes, edges):
    longest = max((len(name) for name in classes), default=0)
    box_width = max(MIN_BOX_WIDTH, longest * CHAR_WIDTH + 30)
    positions = grid_layout(len(classes), box_width)

    ids = {}
    cells = ['<mxCell id="0"/>', '<mxCell id="1" parent="0"/>']
    for i, (name, (x, y)) in enumerate(zip(classes, positions)):
        cell_id = f"c{i}"
        ids[name] = cell_id
        cells.append(
            f'<mxCell id="{cell_id}" value={quoteattr(name)} style="rounded=0;" '
            f'vertex="1" parent="1">'
            f'<mxGeometry x="{x:.0f}" y="{y:.0f}" width="{box_width}" '
            f'height="{BOX_HEIGHT}" as="geometry"/></mxCell>'
        )
    for j, (a, b) in enumerate(edges):
        cells.append(
            f'<mxCell id="e{j}" style="endArrow=none;" edge="1" parent="1" '
            f'source="{ids[a]}" target="{ids[b]}">'
            f'<mxGeometry relative="1" as="geometry"/></mxCell>'
        )

    body = "\n        ".join(cells)
    return (
        '<mxfile>\n'
        '  <diagram name="Page-1">\n'
        '    <mxGraphModel>\n'
        '      <root>\n'
        f'        {body}\n'
        '      </root>\n'
        '    </mxGraphModel>\n'
        '  </diagram>\n'
        '</mxfile>\n'
    )


def main():
    output = sys.argv[1] if len(sys.argv) > 1 else "output.drawio"
    classes, edges = read_commands()
    with open(output, "w", encoding="utf-8") as f:
        f.write(build_xml(classes, edges))
    print(f"Wrote {len(classes)} classes and {len(edges)} connections to {output}")


if __name__ == "__main__":
    main()
