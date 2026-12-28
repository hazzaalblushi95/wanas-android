import io

P = '.github/workflows/focus.yml'
s = io.open(P, encoding='utf8').read()
anchor = u'''      - name: Compile the instrumentation tests (catches test-code errors before the emulator)'''
assert anchor in s
step = u'''      - name: Latin text audit (item 596: every @username/handle/email goes through LtrText)
        run: |
          python3 scripts/ltr_audit.py | tee /tmp/ltr.log
          if grep -q "LTR_AUDIT" /tmp/ltr.log && grep -q "concat=0" /tmp/ltr.log; then
            echo "LTR_AUDIT ok=true"
          else
            echo "LTR_AUDIT ok=false"
            exit 1
          fi

'''
s = s.replace(anchor, step + anchor, 1)
io.open(P, 'w', encoding='utf8').write(s)
import yaml
yaml.safe_load(open(P))
print('yaml ok')
