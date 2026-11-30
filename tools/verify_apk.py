#!/usr/bin/env python3
"""Check the packaged DEX files, not only Gradle's dependency classpath. Stdlib only."""
import argparse
import collections
import hashlib
import json
import struct
import sys
import zipfile
import zlib
from pathlib import Path


def descriptors(data):
    if not data.startswith(b'dex\n') or len(data) < 112:
        raise ValueError('Invalid DEX header')
    expected_size = struct.unpack_from('<I', data, 32)[0]
    if expected_size != len(data):
        raise ValueError(f'DEX file size mismatch: header={expected_size}, actual={len(data)}')
    if struct.unpack_from('<I', data, 36)[0] != 112:
        raise ValueError('Invalid DEX header size')
    if data[12:32] != hashlib.sha1(data[32:]).digest():
        raise ValueError('DEX SHA-1 signature mismatch')
    if struct.unpack_from('<I', data, 8)[0] != zlib.adler32(data[12:]) & 0xffffffff:
        raise ValueError('DEX Adler-32 checksum mismatch')
    strings_offset = struct.unpack_from('<I', data, 60)[0]
    types_offset = struct.unpack_from('<I', data, 68)[0]
    count, classes_offset = struct.unpack_from('<II', data, 96)
    for index in range(count):
        type_index = struct.unpack_from('<I', data, classes_offset + index * 32)[0]
        string_index = struct.unpack_from('<I', data, types_offset + type_index * 4)[0]
        offset = struct.unpack_from('<I', data, strings_offset + string_index * 4)[0]
        # Skip the ULEB128 UTF-16 length; class descriptors do not contain NUL.
        for _ in range(5):
            value = data[offset]
            offset += 1
            if value < 128:
                break
        else:
            raise ValueError('Invalid DEX string length')
        end = data.index(0, offset)
        yield data[offset:end].decode('utf-8', errors='replace')


def verify(path):
    owners = collections.defaultdict(list)
    dex_files = []
    with zipfile.ZipFile(path) as archive:
        bad = archive.testzip()
        if bad:
            raise ValueError('Bad ZIP CRC: ' + bad)
        if len(set(archive.namelist())) != len(archive.namelist()):
            raise ValueError('Duplicate ZIP entries')
        for name in archive.namelist():
            if name.endswith('.dex'):
                dex_files.append(name)
                for descriptor in descriptors(archive.read(name)):
                    owners[descriptor].append(name)
        if not dex_files:
            raise ValueError('No DEX files')
    duplicates = {name: files for name, files in owners.items() if len(files) > 1}
    return dict(apk=Path(path).name, sha256=hashlib.sha256(Path(path).read_bytes()).hexdigest(),
                dex_files=sorted(dex_files), unique_classes=len(owners), duplicate_classes=len(duplicates),
                examples=dict(list(duplicates.items())[:10]), passed=not duplicates)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk')
    parser.add_argument('--report', type=Path)
    args = parser.parse_args()
    try:
        result = verify(args.apk)
    except Exception as exc:
        result = dict(apk=Path(args.apk).name, passed=False, error=str(exc))
        output = json.dumps(result, indent=2)
        print(output, file=sys.stderr)
        if args.report:
            args.report.parent.mkdir(parents=True, exist_ok=True)
            args.report.write_text(output + '\n')
        return 1
    output = json.dumps(result, indent=2)
    print(output)
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(output + '\n')
    return 0 if result['passed'] else 1


if __name__ == '__main__':
    sys.exit(main())
