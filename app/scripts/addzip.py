#!/usr/bin/env python3
"""Adds files to a zip *without* touching its contents (keeps aapt2 output intact)."""
import sys, zipfile, os

def main():
    target, *files = sys.argv[1:]
    with zipfile.ZipFile(target, 'a', zipfile.ZIP_DEFLATED) as z:
        for f in files:
            z.write(f, os.path.basename(f))
    print("added:", ", ".join(os.path.basename(f) for f in files), "->", target)

if __name__ == '__main__':
    main()
