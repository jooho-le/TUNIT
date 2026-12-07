#!/usr/bin/env python3
"""Editable, GitHub-safe SVG artwork using TUNIT's existing palette and orbit motif.
No external images/fonts/scripts/foreignObject and no changes to product assets.
"""
from pathlib import Path
from html import escape
import math
OUT=Path(__file__).resolve().parents[1]/'docs/assets/readme'
OUT.mkdir(parents=True,exist_ok=True)
Y='#FFF21A';P='#A66BFF';BG='#171717';FG='#F5F4EE'
FONT="'Apple SD Gothic Neo','Noto Sans KR','Segoe UI',Arial,sans-serif"
def text(x,y,content,size=20,color=FG,weight=400,anchor='start',spacing=None,font=None,extra=''):
 return f'<text x="{x}" y="{y}" fill="{color}" font-family="{font or FONT}" font-size="{size}" font-weight="{weight}" text-anchor="{anchor}"'+(f' letter-spacing="{spacing}"' if spacing is not None else '')+f' {extra}>{escape(content)}</text>'
def line(x1,y1,x2,y2,color=FG,opacity=.2,width=1,extra=''):
 return f'<path d="M{x1} {y1}H{x2}" stroke="{color}" stroke-opacity="{opacity}" stroke-width="{width}" {extra}/>' if y1==y2 else f'<path d="M{x1} {y1}L{x2} {y2}" stroke="{color}" stroke-opacity="{opacity}" stroke-width="{width}" {extra}/>'
def rect(x,y,w,h,color=BG,r=0,stroke=None,opacity=None):
 return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{color}"'+(f' stroke="{stroke}"' if stroke else '')+(f' fill-opacity="{opacity}"' if opacity is not None else '')+'/>'
def circle(cx,cy,r,fill='none',stroke=None,opacity=1,width=1):
 return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"'+(f' stroke="{stroke}" stroke-width="{width}"' if stroke else '')+f' opacity="{opacity}"/>'
def save(name,w,h,title,desc,body):
 out=f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" aria-labelledby="title desc"><title id="title">{escape(title)}</title><desc id="desc">{escape(desc)}</desc>{body}</svg>\n';(OUT/name).write_text(out)
# Editorial cover: original type and orbital illustration, no UI mockup.
s=rect(0,0,1600,640)+line(72,94,1528,94)+circle(82,57,5,Y)+text(104,64,'THE LISTENING CLUB',17,Y,500,spacing=3)+text(1528,64,'TUNIT / PROJECT BOOK 01',15,anchor='end',spacing=2)
s+=text(66,309,'Tunit',280,Y,700,spacing=-18,font='Georgia,Times,serif',extra='font-style="italic"')+circle(783,287,16,P)
s+=text(80,414,'같은 취향에서,',61,weight=600,spacing=-2)+text(80,494,'새로운 연결로.',61,weight=600,spacing=-2)
s+='<g fill="none" stroke="#A66BFF">'+''.join(circle(1240,314,r,stroke=P,opacity=.65 if r==208 else .38) for r in [208,156,104])+f'<ellipse cx="1240" cy="314" rx="276" ry="91" transform="rotate(-32 1240 314)" stroke-width="2"/>'+line(940,314,1540,314,P,.2)+line(1240,52,1240,570,P,.2)+'</g>'
s+=circle(1240,314,43,BG,P)+circle(1455,197,16,Y)+circle(1040,440,11,P)+circle(1295,413,7,Y)
s+='<path d="m1225 313 11 13 25-28" fill="none" stroke="#FFF21A" stroke-width="3" stroke-linecap="round"/>'
s+=line(80,542,1520,542)+text(80,595,'TASTE.',21,Y,500,spacing=3)+text(250,595,'/',21,P)+text(295,595,'TUNE.',21,Y,500,spacing=3)+text(445,595,'/',21,P)+text(490,595,'TOGETHER.',21,Y,500,spacing=3)+text(1520,595,'SAME TASTE. NEW CONNECTION.',15,anchor='end',spacing=1.5)
save('cover.svg',1600,640,'TUNIT — 같은 취향에서, 새로운 연결로.','TUNIT의 노랑·차콜·보라와 기존 궤도 모티프를 사용한 프로젝트 소개 표지.',s)
# Three small feature covers; abstract illustrations, not fake product screenshots.
for n,slug,label,title in [(1,'taste','TASTE','취향을 고르다'),(2,'discover','DISCOVER','닮은 사람을 찾다'),(3,'connect','CONNECT','음악으로 이어지다')]:
 s=rect(0,0,520,340)+text(30,42,f'0{n} / {label}',14,P,500,spacing=2)+line(30,65,490,65)
 if n==1:
  s+=rect(132,91,205,151,P,9)+circle(235,167,62,BG)+''.join(circle(235,167,r,stroke=FG,opacity=.23) for r in [47,37,26])+circle(235,167,9,Y)
  s+=rect(297,122,92,91,Y,5)
  for i in range(5):s+=circle(310+i*15,227,4,Y)
  s+=text(342,160,'5',26,BG,600,anchor='middle')+text(342,187,'ARTISTS',10,BG,500,anchor='middle')
 elif n==2:
  s+=circle(214,167,73,stroke=P,width=2)+circle(306,167,73,stroke=Y,width=2)
  s+='<path d="M260 110a73 73 0 0 1 0 114 73 73 0 0 1 0-114Z" fill="#A66BFF" opacity=".35"/>'
  s+=circle(260,167,18,Y)+line(150,167,370,167,FG,.25)+circle(147,128,5,P)+circle(373,207,5,Y)
 else:
  s+=rect(92,96,210,82,P,15)+'<path d="M119 176v21l29-21" fill="#A66BFF"/>'
  for i,h in enumerate([16,31,44,23,38,49,30,16]):s+=line(130+i*17,137-h/2,130+i*17,137+h/2,BG,1,4)
  s+=rect(234,181,190,59,Y,14)+'<path d="M397 237v16l-23-16" fill="#FFF21A"/>'+circle(270,210,6,BG)+circle(295,210,6,BG)+circle(320,210,6,BG)
 s+=text(30,306,title,31,FG,500,spacing=-1)
 save(f'feature-{slug}.svg',520,340,title,'TUNIT 기능을 소개하는 추상 그래픽. 실제 화면은 README의 별도 캡처에 있습니다.',s)
# Usage journey.
s=rect(0,0,1480,255)
for i,(en,ko) in enumerate([('SELECT','5명의 아티스트 · 10곡의 음악'),('DISCOVER','공통 취향과 새로운 음악 발견'),('CONNECT','관심 요청 · 수락으로 연결'),('TOGETHER','음악 대화 · 공동 플레이리스트')]):
 x=40+i*360;s+=rect(x,32,320,188,'#242424',8)+rect(x,32,320,3,Y if i%2==0 else P)+text(x+25,74,f'0{i+1}',16,P,500,spacing=2)+text(x+25,127,en,31,FG,600,spacing=1)+text(x+25,180,ko,18,FG)
 if i<3:s+=f'<path d="M{x+331} 125h19m-7-7 7 7-7 7" fill="none" stroke="#A66BFF" stroke-width="2"/>'
save('journey.svg',1480,255,'TUNIT 사용 흐름','취향 선택 → 사람과 음악 발견 → 관심 요청과 수락 → 대화와 공동 목록.',s)
# Architecture: three columns, readable labels, orthogonal connectors.
s=rect(0,0,1400,1030)+text(54,56,'SYSTEM ARCHITECTURE',17,P,500,spacing=2.5)+text(54,118,'화면에서 서버로, 취향에서 연결로.',42,FG,600,spacing=-1)+text(1346,56,'TUNIT',17,Y,500,anchor='end',spacing=3)
s+='<defs><marker id="arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0 10 5 0 10Z" fill="#A66BFF"/></marker></defs>'
def edge(d,label=None,lx=0,ly=0,dashed=False,both=False):
 out=f'<path d="{d}" fill="none" stroke="#A66BFF" stroke-width="2" marker-end="url(#arrow)"'+(' marker-start="url(#arrow)"' if both else '')+(' stroke-dasharray="7 6"' if dashed else '')+'/>'
 if label:out+=text(lx,ly,label,15,P,anchor='middle')
 return out
s+=edge('M414 272H518','/api/v1',466,254)+edge('M880 272H982','쿠키 · CSRF',932,252)+edge('M1165 365V443')
s+=edge('M414 549H518',dashed=True,both=True)+edge('M760 653V741','JPA',792,706)+edge('M984 835H883','migrate',933,816)+edge('M414 835H518','apply',466,816,dashed=True)
def panel(x,y,w,h,kicker,title,lines,accent=P):
 out=rect(x,y,w,h,'#222222',10,stroke='#4E4858')+rect(x,y,4,h,accent,2)+text(x+25,y+34,kicker,13,accent,500,spacing=1.5)+text(x+25,y+77,title,29,FG,600)
 for i,v in enumerate(lines):out+=text(x+25,y+112+i*29,v,18,FG)
 return out
s+=panel(54,181,360,184,'01 / CLIENT','React + TypeScript',['라우트 · 세션 · 화면 상태','Vite 개발 화면 :5173'],Y)
s+=panel(520,181,360,184,'02 / SAME ORIGIN','Vite / Nginx',['개발: Vite 프록시','배포: Nginx → loopback API'])
s+=panel(984,181,360,184,'03 / ACCESS CONTROL','Spring Security',['BCrypt · 서버 세션 · CSRF','당사자 · 작성자 권한 검사'])
s+=panel(520,445,824,208,'04 / APPLICATION','Spring Boot · JPA',['Controller / DTO → Service → Repository / EntityManager','인증 · 취향 · 추천 · 초대 · 관심 / 연결 · 팔로우 · 협업 / 피드','사용자 쌍 잠금 · 트랜잭션 · 현재 연결 / 공개 상태 재확인'],Y)
s+=panel(54,445,360,208,'OPTIONAL / DEFAULT OFF','외부 음악 공급자',['명시적 search / resolve','캐시 · 요청 제한 · timeout','검수된 식별자만 DB 저장'])
s+=panel(520,743,360,184,'05 / PERSISTENCE','PostgreSQL 16',['22개 도메인 테이블','UUID · FK · UNIQUE · CHECK'],Y)
s+=panel(984,743,360,184,'SCHEMA VERSIONING','Flyway V1–V5',['검증된 버전 순서로 적용','기존 UUID · 선호 데이터 유지'])
s+=panel(54,743,360,184,'EXPLICIT ADMIN CLI','검수 manifest 적재',['음악 메타데이터 → 사진','허용 호스트 · 권리 검수'])
s+=line(54,971,1346,971)+text(54,1007,'현재 코드 기준 · 운영/채점 환경 분리 · DB와 Spring은 외부 직접 공개하지 않음',17,FG)+text(1346,1007,'DEFAULT: SAME ORIGIN',13,P,anchor='end',spacing=1)
save('architecture.svg',1400,1030,'TUNIT 시스템 아키텍처','React → 개발 Vite 또는 배포 Nginx → Spring Security → Spring/JPA → PostgreSQL. 외부 검색 기본 OFF, 명시적 관리자 적재와 Flyway 분리.',s)
print('Created 6 GitHub-safe SVG assets:',OUT)
