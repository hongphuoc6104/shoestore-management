"""Open the generated .docx in headless LibreOffice, update every index (TOC, list of
tables, list of figures) and fields, then save the final .docx and export the .pdf.

Usage: python3 finalize.py <in.docx> <out.docx> <out.pdf>
"""
import os
import subprocess
import sys
import time

import uno
from com.sun.star.beans import PropertyValue


def prop(name, value):
    p = PropertyValue()
    p.Name = name
    p.Value = value
    return p


def main(src, out_docx, out_pdf):
    port = 2002 + (os.getpid() % 500)
    profile = f"file:///tmp/lo_report_profile_{os.getuid()}"
    proc = subprocess.Popen([
        "soffice", "--headless", "--invisible", "--norestore", "--nologo",
        f"-env:UserInstallation={profile}",
        f"--accept=socket,host=127.0.0.1,port={port};urp;StarOffice.ComponentContext",
    ], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        local = uno.getComponentContext()
        resolver = local.ServiceManager.createInstanceWithContext("com.sun.star.bridge.UnoUrlResolver", local)
        ctx = None
        for _ in range(60):
            try:
                ctx = resolver.resolve(f"uno:socket,host=127.0.0.1,port={port};urp;StarOffice.ComponentContext")
                break
            except Exception:
                time.sleep(0.5)
        if ctx is None:
            raise RuntimeError("cannot connect to soffice")
        desktop = ctx.ServiceManager.createInstanceWithContext("com.sun.star.frame.Desktop", ctx)
        url = uno.systemPathToFileUrl(os.path.abspath(src))
        doc = desktop.loadComponentFromURL(url, "_blank", 0, (prop("Hidden", True),))
        # update fields + indexes twice (page numbers can shift after the first update)
        for _ in range(2):
            doc.getTextFields().refresh()
            idx = doc.getDocumentIndexes()
            for i in range(idx.getCount()):
                idx.getByIndex(i).update()
            doc.refresh()
        pages = doc.getCurrentController().getPropertyValue("PageCount")
        doc.storeToURL(uno.systemPathToFileUrl(os.path.abspath(out_docx)),
                       (prop("FilterName", "MS Word 2007 XML"),))
        doc.storeToURL(uno.systemPathToFileUrl(os.path.abspath(out_pdf)),
                       (prop("FilterName", "writer_pdf_Export"),))
        print(f"indexes={idx.getCount()} pages={pages}")
        doc.close(True)
    finally:
        try:
            desktop.terminate()
        except Exception:
            pass
        time.sleep(1)
        proc.terminate()
        try:
            proc.wait(10)
        except Exception:
            proc.kill()


if __name__ == "__main__":
    main(*sys.argv[1:4])
