"""Minimal NBT (Java edition, big-endian) reader and writer for structure templates."""
import gzip, io, struct

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class Tag:
	"""Explicitly typed value, for lists and numbers whose type cannot be inferred."""

	def __init__(self, type_, value, elem=None):
		self.type, self.value, self.elem = type_, value, elem


def _type_of(v):
	if isinstance(v, Tag):
		return v.type
	if isinstance(v, bool) or isinstance(v, int):
		return INT
	if isinstance(v, float):
		return DOUBLE
	if isinstance(v, str):
		return STRING
	if isinstance(v, dict):
		return COMPOUND
	if isinstance(v, list):
		return LIST
	raise TypeError(type(v))


def _write_payload(out, t, v):
	if isinstance(v, Tag):
		elem = v.elem
		v = v.value
	else:
		elem = None
	if t == BYTE:
		out.write(struct.pack(">b", v))
	elif t == SHORT:
		out.write(struct.pack(">h", v))
	elif t == INT:
		out.write(struct.pack(">i", int(v)))
	elif t == LONG:
		out.write(struct.pack(">q", v))
	elif t == FLOAT:
		out.write(struct.pack(">f", v))
	elif t == DOUBLE:
		out.write(struct.pack(">d", v))
	elif t == STRING:
		b = v.encode("utf-8")
		out.write(struct.pack(">H", len(b)) + b)
	elif t == LIST:
		et = elem if elem is not None else (_type_of(v[0]) if v else END)
		out.write(struct.pack(">bi", et, len(v)))
		for x in v:
			_write_payload(out, et, x)
	elif t == COMPOUND:
		for k, x in v.items():
			xt = _type_of(x)
			out.write(struct.pack(">b", xt))
			_write_payload(out, STRING, k)
			_write_payload(out, xt, x)
		out.write(b"\0")
	elif t == INT_ARRAY:
		out.write(struct.pack(">i", len(v)) + struct.pack(f">{len(v)}i", *v))
	else:
		raise ValueError(t)


def write_gz(path, root):
	buf = io.BytesIO()
	buf.write(struct.pack(">b", COMPOUND))
	_write_payload(buf, STRING, "")
	_write_payload(buf, COMPOUND, root)
	with open(path, "wb") as f:
		# fixed mtime keeps the files byte-identical between runs
		with gzip.GzipFile(fileobj=f, mode="wb", mtime=0) as g:
			g.write(buf.getvalue())


def _read(inp, t):
	r = lambda fmt: struct.unpack(fmt, inp.read(struct.calcsize(fmt)))[0]
	if t == BYTE: return r(">b")
	if t == SHORT: return r(">h")
	if t == INT: return r(">i")
	if t == LONG: return r(">q")
	if t == FLOAT: return r(">f")
	if t == DOUBLE: return r(">d")
	if t == BYTE_ARRAY: return list(inp.read(r(">i")))
	if t == STRING: return inp.read(r(">H")).decode("utf-8")
	if t == LIST:
		et, n = r(">b"), r(">i")
		return [_read(inp, et) for _ in range(n)]
	if t == COMPOUND:
		d = {}
		while True:
			xt = r(">b")
			if xt == END:
				return d
			k = _read(inp, STRING)
			d[k] = _read(inp, xt)
	if t == INT_ARRAY: return [r(">i") for _ in range(r(">i"))]
	if t == LONG_ARRAY: return [r(">q") for _ in range(r(">i"))]
	raise ValueError(t)


def read_gz(path):
	inp = io.BytesIO(gzip.open(path).read())
	t = struct.unpack(">b", inp.read(1))[0]
	_read(inp, STRING)
	return _read(inp, t)
