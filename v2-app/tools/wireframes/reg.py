"""Screen registry. Every wireframe is registered once; the build script renders HTML/PNG and the catalogue from it."""
S = []


def reg(id, title, kind, room, group, purpose, elements, notes, data, time, nxt, body):
    """elements[i] is described by the red callout at notes[i] (x, y) on the wireframe."""
    assert len(elements) == len(notes), id
    S.append(dict(id=id, title=title, kind=kind, room=room, group=group, purpose=purpose, elements=elements,
                  notes=notes, data=data, time=time, nxt=nxt, body=body))
